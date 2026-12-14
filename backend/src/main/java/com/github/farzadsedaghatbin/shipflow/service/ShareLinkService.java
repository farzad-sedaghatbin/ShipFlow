package com.github.farzadsedaghatbin.shipflow.service;

import com.github.farzadsedaghatbin.shipflow.dto.CreateShareLinkRequest;
import com.github.farzadsedaghatbin.shipflow.dto.ShareLinkDTO;
import com.github.farzadsedaghatbin.shipflow.dto.SharedViewDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Pitch;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.ShareLink;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ShareResourceType;
import com.github.farzadsedaghatbin.shipflow.exception.ResourceNotFoundException;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ShareLinkRepository;
import com.github.farzadsedaghatbin.shipflow.repository.UserRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.OffsetDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShareLinkService {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final ShareLinkRepository shareLinkRepository;
  private final PitchRepository pitchRepository;
  private final UserRepository userRepository;
  private final ProjectService projectService;
  private final SharedViewService sharedViewService;

  /** Operators can switch public links off for the whole installation. */
  @Value("${app.sharing.public-links-enabled:true}")
  private boolean enabled;

  @Transactional
  public ShareLinkDTO create(CreateShareLinkRequest request) {
    if (!enabled) {
      throw new IllegalArgumentException("Public share links are switched off on this server");
    }
    requireAccess(request.resourceType(), request.resourceId());
    byte[] bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    ShareLink link = shareLinkRepository.save(ShareLink.builder().tokenHash(hash(token))
        .resourceType(request.resourceType()).resourceId(request.resourceId())
        .createdBy(userRepository.findByUsername(username).orElse(null))
        .expiresAt(request.expiresInDays() == null ? null : OffsetDateTime.now().plusDays(request.expiresInDays()))
        .build());
    return toDTO(link, token);
  }

  @Transactional(readOnly = true)
  public List<ShareLinkDTO> list(ShareResourceType type, Long resourceId) {
    requireAccess(type, resourceId);
    return shareLinkRepository.findByResourceTypeAndResourceIdAndRevokedAtIsNullOrderByCreatedAtDesc(type, resourceId)
        .stream().map(link -> toDTO(link, null)).toList();
  }

  @Transactional
  public void revoke(Long id) {
    ShareLink link = shareLinkRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Share link not found with id: " + id));
    requireAccess(link.getResourceType(), link.getResourceId());
    if (link.getRevokedAt() == null) {
      link.setRevokedAt(OffsetDateTime.now());
    }
  }

  /**
   * What an anonymous visitor sees. Unknown, revoked, expired and deleted are all empty so a
   * visitor cannot tell them apart.
   */
  @Transactional
  public Optional<SharedViewDTO> open(String token) {
    if (!enabled) {
      return Optional.empty();
    }
    OffsetDateTime now = OffsetDateTime.now();
    Optional<ShareLink> found = shareLinkRepository.findByTokenHash(hash(token))
        .filter(l -> l.getRevokedAt() == null && (l.getExpiresAt() == null || l.getExpiresAt().isAfter(now)));
    if (found.isEmpty()) {
      return Optional.empty();
    }
    ShareLink link = found.get();
    Optional<SharedViewDTO> view = switch (link.getResourceType()) {
      case PITCH -> sharedViewService.pitch(link.getResourceId());
      case HILL_CHART -> sharedViewService.hillChart(link.getResourceId());
      case ROADMAP -> sharedViewService.roadmap(link.getResourceId());
    };
    view.ifPresent(v -> shareLinkRepository.recordView(link.getId(), now));
    return view;
  }

  private void requireAccess(ShareResourceType type, Long resourceId) {
    if (type == ShareResourceType.ROADMAP) {
      projectService.requireProjectAccess(resourceId);
      return;
    }
    Pitch pitch = pitchRepository.findByIdNotDeleted(resourceId)
        .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + resourceId));
    Project project = SharedViewService.projectOf(pitch);
    if (project == null) {
      throw new IllegalArgumentException("This pitch has no project yet. Move it to a project or bet it, then share it");
    }
    projectService.requireProjectAccess(project.getId());
  }

  private ShareLinkDTO toDTO(ShareLink link, String token) {
    return new ShareLinkDTO(link.getId(), link.getResourceType(), link.getResourceId(), token,
        link.getCreatedBy() == null ? null : link.getCreatedBy().getUsername(), link.getCreatedAt(),
        link.getExpiresAt(), link.getLastViewedAt(), link.getViewCount());
  }

  private static String hash(String token) {
    try {
      return HexFormat.of()
          .formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
