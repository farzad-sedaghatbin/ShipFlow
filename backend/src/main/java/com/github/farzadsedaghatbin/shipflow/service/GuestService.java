package com.github.farzadsedaghatbin.shipflow.service;

import com.github.farzadsedaghatbin.shipflow.dto.ChangePasswordRequest;
import com.github.farzadsedaghatbin.shipflow.dto.CreateGuestRequest;
import com.github.farzadsedaghatbin.shipflow.dto.GuestDTO;
import com.github.farzadsedaghatbin.shipflow.dto.GuestProjectDTO;
import com.github.farzadsedaghatbin.shipflow.dto.SharedViewDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.User;
import com.github.farzadsedaghatbin.shipflow.entity.UserProject;
import com.github.farzadsedaghatbin.shipflow.entity.UserRole;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ProjectRole;
import com.github.farzadsedaghatbin.shipflow.exception.ResourceNotFoundException;
import com.github.farzadsedaghatbin.shipflow.license.LicenseLimits;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.UserProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Guest accounts: external people who read one project through the guest portal. A guest is a user
 * with role {@link UserRole#GUEST} and exactly one project assignment; {@code GuestAccessFilter}
 * keeps them away from the rest of the API. Guests take a licence seat like any other active user.
 */
@Service
@RequiredArgsConstructor
public class GuestService {

  private final UserRepository userRepository;
  private final UserProjectRepository userProjectRepository;
  private final ProjectRepository projectRepository;
  private final PitchRepository pitchRepository;
  private final ProjectService projectService;
  private final SharedViewService sharedViewService;
  private final UserService userService;
  private final LicenseLimits licenseLimits;
  private final PasswordEncoder passwordEncoder;

  @Transactional(readOnly = true)
  public List<GuestDTO> list(Long projectId) {
    projectService.requireProjectAccess(projectId);
    return userProjectRepository.findByProjectIdEager(projectId).stream().map(UserProject::getUser)
        .filter(u -> u.getRole() == UserRole.GUEST && u.getDeletedAt() == null).map(this::toDTO).toList();
  }

  @CacheEvict(value = "users", allEntries = true)
  @Transactional
  public GuestDTO create(Long projectId, CreateGuestRequest request) {
    projectService.requireProjectAccess(projectId);
    Project project = projectRepository.findById(projectId)
        .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
    String username = request.username().trim();
    String email = request.email() == null || request.email().isBlank() ? null : request.email().trim();
    if (userRepository.existsByUsername(username)) {
      throw new IllegalArgumentException("That username is already taken");
    }
    if (email != null && userRepository.findByEmail(email).isPresent()) {
      throw new IllegalArgumentException("That e-mail address already belongs to an account");
    }
    licenseLimits.assertSeatAvailable(userRepository.countByIsActiveTrueAndDeletedAtIsNull());

    User guest = userRepository.save(User.builder().username(username).email(email)
        .password(passwordEncoder.encode(request.password())).role(UserRole.GUEST).isActive(true).build());
    String inviter = SecurityContextHolder.getContext().getAuthentication().getName();
    userProjectRepository.save(UserProject.builder().user(guest).project(project).projectRole(ProjectRole.VIEWER)
        .grantedBy(userRepository.findByUsername(inviter).orElse(null)).build());
    return toDTO(guest);
  }

  /** Soft-deletes the guest, which also ends any session they have open. */
  @CacheEvict(value = "users", allEntries = true)
  @Transactional
  public void remove(Long projectId, Long userId) {
    projectService.requireProjectAccess(projectId);
    User guest = userRepository.findById(userId).filter(u -> u.getRole() == UserRole.GUEST)
        .filter(u -> userProjectRepository.existsByUserIdAndProjectId(userId, projectId))
        .orElseThrow(() -> new ResourceNotFoundException("Guest not found with id: " + userId));
    guest.setIsActive(false);
    guest.setDeletedAt(LocalDateTime.now());
    userProjectRepository.deleteByUserIdAndProjectId(userId, projectId);
  }

  @Transactional(readOnly = true)
  public GuestProjectDTO myProject() {
    Project project = currentGuestProject();
    return new GuestProjectDTO(project.getName(),
        pitchRepository.findByProjectIdNotDeleted(project.getId()).stream()
            .filter(SharedViewService::isPublishable)
            .sorted(Comparator.comparing(com.github.farzadsedaghatbin.shipflow.entity.Pitch::getId).reversed())
            .map(p -> new GuestProjectDTO.Item(p.getId(), p.getTitle(), p.getStatus().name())).toList());
  }

  @Transactional(readOnly = true)
  public SharedViewDTO myRoadmap() {
    return sharedViewService.roadmap(currentGuestProject().getId())
        .orElseThrow(() -> new ResourceNotFoundException("Roadmap not found"));
  }

  /** Another project's pitch, or one still being drafted, looks the same as a missing one. */
  @Transactional(readOnly = true)
  public SharedViewDTO myPitch(Long pitchId) {
    Long projectId = currentGuestProject().getId();
    boolean visible = pitchRepository.findByIdNotDeleted(pitchId).filter(SharedViewService::isPublishable)
        .map(SharedViewService::projectOf).map(p -> p.getId().equals(projectId)).orElse(false);
    return (visible ? sharedViewService.pitch(pitchId) : java.util.Optional.<SharedViewDTO>empty())
        .orElseThrow(() -> new ResourceNotFoundException("Pitch not found with id: " + pitchId));
  }

  @Transactional
  public void changeMyPassword(ChangePasswordRequest request) {
    userService.changePassword(currentGuest().getId(), request);
  }

  private User currentGuest() {
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    return userRepository.findByUsername(username).filter(u -> u.getRole() == UserRole.GUEST)
        .orElseThrow(() -> new ResourceNotFoundException("Guest not found"));
  }

  private Project currentGuestProject() {
    return userProjectRepository.findByUserId(currentGuest().getId()).stream().map(UserProject::getProject)
        .filter(p -> Boolean.TRUE.equals(p.getIsActive())).findFirst()
        .orElseThrow(() -> new ResourceNotFoundException("No project is shared with this account"));
  }

  private GuestDTO toDTO(User user) {
    return new GuestDTO(user.getId(), user.getUsername(), user.getEmail(), user.getCreatedAt());
  }
}
