package com.github.farzadsedaghatbin.shipflow.service;

import com.github.farzadsedaghatbin.shipflow.dto.SharedViewDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Pitch;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.enums.PitchStatus;
import com.github.farzadsedaghatbin.shipflow.repository.EpicRepository;
import com.github.farzadsedaghatbin.shipflow.repository.HillChartPointRepository;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Builds {@link SharedViewDTO}. It does no access checks of its own: callers decide who may see
 * which pitch or project before calling. Deleted items and inactive projects resolve to empty.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SharedViewService {

  private final PitchRepository pitchRepository;
  private final ProjectRepository projectRepository;
  private final EpicRepository epicRepository;
  private final HillChartPointRepository hillChartPointRepository;

  /** The project a pitch belongs to: its cycle's, else its own, else its epic's. */
  public static Project projectOf(Pitch pitch) {
    if (pitch.getCycle() != null && pitch.getCycle().getProject() != null) {
      return pitch.getCycle().getProject();
    }
    if (pitch.getProject() != null) {
      return pitch.getProject();
    }
    return pitch.getEpic() != null ? pitch.getEpic().getProject() : null;
  }

  /** Ideas and drafts are still internal thinking: outsiders do not get them in lists. */
  public static boolean isPublishable(Pitch pitch) {
    return pitch.getStatus() != PitchStatus.IDEA && pitch.getStatus() != PitchStatus.DRAFT;
  }

  public Optional<SharedViewDTO> pitch(Long pitchId) {
    return livePitch(pitchId).map(p -> new SharedViewDTO("PITCH", projectOf(p).getName(),
        new SharedViewDTO.Pitch(p.getId(), p.getTitle(), p.getStatus().name(), p.getAppetiteDays(), p.getDescription(),
            p.getProblemStatement(), p.getSolution(), p.getRabbitHoles(), p.getRisks(), p.getNoGos()),
        scopes(p.getId()), null));
  }

  public Optional<SharedViewDTO> hillChart(Long pitchId) {
    return livePitch(pitchId).map(p -> new SharedViewDTO("HILL_CHART", projectOf(p).getName(),
        new SharedViewDTO.Pitch(p.getId(), p.getTitle(), p.getStatus().name(), p.getAppetiteDays(), null, null, null,
            null, null, null),
        scopes(p.getId()), null));
  }

  public Optional<SharedViewDTO> roadmap(Long projectId) {
    return projectRepository.findById(projectId).filter(p -> Boolean.TRUE.equals(p.getIsActive()))
        .map(project -> new SharedViewDTO("ROADMAP", project.getName(), null, null,
            epics(projectId)));
  }

  private Optional<Pitch> livePitch(Long id) {
    return pitchRepository.findByIdNotDeleted(id)
        .filter(p -> projectOf(p) != null && Boolean.TRUE.equals(projectOf(p).getIsActive()));
  }

  private List<SharedViewDTO.Scope> scopes(Long pitchId) {
    return hillChartPointRepository.findByPitchId(pitchId).stream()
        .filter(point -> point.getLinkedTask() == null || point.getLinkedTask().getDeletedAt() == null)
        .map(point -> new SharedViewDTO.Scope(point.getScope(), point.getPosition())).toList();
  }

  private List<SharedViewDTO.Epic> epics(Long projectId) {
    return epicRepository.findByProjectIdNotDeleted(projectId).stream()
        .sorted(Comparator
            .comparing((com.github.farzadsedaghatbin.shipflow.entity.Epic e) -> e.getTargetStartDate(),
                Comparator.nullsLast(Comparator.<LocalDate>naturalOrder()))
            .thenComparing(com.github.farzadsedaghatbin.shipflow.entity.Epic::getId))
        .map(e -> new SharedViewDTO.Epic(e.getName(), e.getStatus().name(), e.getColor(), e.getTargetStartDate(),
            e.getTargetEndDate(),
            e.getPitches().stream().filter(p -> p.getDeletedAt() == null && isPublishable(p))
                .map(p -> new SharedViewDTO.RoadmapItem(p.getTitle(), p.getStatus().name())).toList()))
        .toList();
  }
}
