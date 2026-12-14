package com.github.farzadsedaghatbin.shipflow.service;

import com.github.farzadsedaghatbin.shipflow.dto.PitchTemplateDTO;
import com.github.farzadsedaghatbin.shipflow.entity.PitchTemplate;
import com.github.farzadsedaghatbin.shipflow.exception.ResourceNotFoundException;
import com.github.farzadsedaghatbin.shipflow.repository.PitchTemplateRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import java.time.OffsetDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class PitchTemplateService {

  private final PitchTemplateRepository templateRepository;
  private final ProjectRepository projectRepository;
  private final ProjectService projectService;

  @Transactional(readOnly = true)
  public List<PitchTemplateDTO> list(Long projectId) {
    if (projectId != null) {
      projectService.requireProjectAccess(projectId);
    }
    return templateRepository.findUsable(projectId).stream().map(this::toDTO).toList();
  }

  @Transactional
  public PitchTemplateDTO create(PitchTemplateDTO request) {
    requireWriteAccess(request.getProjectId());
    PitchTemplate template = PitchTemplate.builder().name(request.getName().trim())
        .project(request.getProjectId() == null ? null
            : projectRepository.findById(request.getProjectId()).orElseThrow(
                () -> new ResourceNotFoundException("Project not found with id: " + request.getProjectId())))
        .problemStatement(request.getProblemStatement()).solution(request.getSolution())
        .rabbitHoles(request.getRabbitHoles()).risks(request.getRisks()).noGos(request.getNoGos())
        .appetiteDays(request.getAppetiteDays()).build();
    return toDTO(templateRepository.save(template));
  }

  @Transactional
  public void delete(Long id) {
    PitchTemplate template = templateRepository.findById(id).filter(t -> t.getDeletedAt() == null)
        .orElseThrow(() -> new ResourceNotFoundException("Pitch template not found with id: " + id));
    requireWriteAccess(template.getProject() == null ? null : template.getProject().getId());
    template.setDeletedAt(OffsetDateTime.now());
    templateRepository.save(template);
  }

  /** Templates shared by every project are for ADMINs; project templates need access to that project. */
  private void requireWriteAccess(Long projectId) {
    if (projectId != null) {
      projectService.requireProjectAccess(projectId);
      return;
    }
    boolean admin = SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
        .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    if (!admin) {
      throw new AccessDeniedException("Only administrators can change templates shared by all projects");
    }
  }

  private PitchTemplateDTO toDTO(PitchTemplate t) {
    return PitchTemplateDTO.builder().id(t.getId()).name(t.getName())
        .projectId(t.getProject() == null ? null : t.getProject().getId()).problemStatement(t.getProblemStatement())
        .solution(t.getSolution()).rabbitHoles(t.getRabbitHoles()).risks(t.getRisks()).noGos(t.getNoGos())
        .appetiteDays(t.getAppetiteDays()).build();
  }
}
