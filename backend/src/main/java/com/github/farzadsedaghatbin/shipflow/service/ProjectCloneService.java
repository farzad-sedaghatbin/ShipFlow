package com.github.farzadsedaghatbin.shipflow.service;

import com.github.farzadsedaghatbin.shipflow.dto.CloneProjectRequest;
import com.github.farzadsedaghatbin.shipflow.dto.CreateProjectRequest;
import com.github.farzadsedaghatbin.shipflow.dto.ProjectDTO;
import com.github.farzadsedaghatbin.shipflow.entity.CustomFieldDefinition;
import com.github.farzadsedaghatbin.shipflow.entity.Cycle;
import com.github.farzadsedaghatbin.shipflow.entity.Epic;
import com.github.farzadsedaghatbin.shipflow.entity.HillChartPoint;
import com.github.farzadsedaghatbin.shipflow.entity.Pitch;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.Task;
import com.github.farzadsedaghatbin.shipflow.entity.enums.EpicStatus;
import com.github.farzadsedaghatbin.shipflow.entity.enums.PitchStatus;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ProjectType;
import com.github.farzadsedaghatbin.shipflow.entity.enums.TaskStatus;
import com.github.farzadsedaghatbin.shipflow.exception.ResourceNotFoundException;
import com.github.farzadsedaghatbin.shipflow.repository.CustomFieldDefinitionRepository;
import com.github.farzadsedaghatbin.shipflow.repository.CycleRepository;
import com.github.farzadsedaghatbin.shipflow.repository.EpicRepository;
import com.github.farzadsedaghatbin.shipflow.repository.HillChartPointRepository;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TaskRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Copies a project's plan into a new project: custom field definitions, epics, pitches and tasks.
 *
 * <p>
 * Only the plan is copied, never its history: everything starts unscheduled (no cycle, release or
 * due date), unassigned and not started. Members, comments, attachments, work logs and automations
 * stay with the source.
 */
@Service
@RequiredArgsConstructor
public class ProjectCloneService {

  private final ProjectService projectService;
  private final ProjectRepository projectRepository;
  private final CycleRepository cycleRepository;
  private final EpicRepository epicRepository;
  private final PitchRepository pitchRepository;
  private final TaskRepository taskRepository;
  private final HillChartPointRepository hillChartPointRepository;
  private final CustomFieldDefinitionRepository customFieldDefinitionRepository;

  @CacheEvict(value = {"projects", "roadmap"}, allEntries = true)
  @Transactional
  public ProjectDTO cloneProject(Long sourceId, CloneProjectRequest request) {
    projectService.requireProjectAccess(sourceId);
    Project source = projectRepository.findById(sourceId)
        .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + sourceId));

    // create() checks the key, grants the creator access and makes the Kanban cycle
    ProjectDTO created = projectService.create(CreateProjectRequest.builder().name(request.getName())
        .projectKey(request.getProjectKey())
        .description(request.getDescription() != null ? request.getDescription() : source.getDescription())
        .color(source.getColor()).logoUrl(source.getLogoUrl()).projectType(source.getProjectType()).build());
    Project target = projectRepository.findById(created.getId()).orElseThrow();
    target.setEnableRetrospectives(source.getEnableRetrospectives());

    if (request.isIncludeCustomFields()) {
      copyCustomFields(source, target);
    }
    Map<Long, Epic> epics = request.isIncludeEpics() ? copyEpics(source, target) : Map.of();
    Map<Long, Pitch> pitches = request.isIncludePitches() ? copyPitches(source, target, epics) : Map.of();
    if (request.isIncludeTasks()) {
      copyTasks(source, target, epics, pitches);
    }
    return projectService.findByIdCached(target.getId());
  }

  private void copyCustomFields(Project source, Project target) {
    for (CustomFieldDefinition field : customFieldDefinitionRepository.findByProject_IdAndDeletedAtIsNull(source.getId())) {
      customFieldDefinitionRepository.save(CustomFieldDefinition.builder().name(field.getName())
          .description(field.getDescription()).fieldType(field.getFieldType()).entityType(field.getEntityType())
          .project(target).required(field.getRequired()).sortOrder(field.getSortOrder())
          .options(field.getOptions()).build());
    }
  }

  private Map<Long, Epic> copyEpics(Project source, Project target) {
    Map<Long, Epic> copies = new HashMap<>();
    for (Epic epic : epicRepository.findByProjectIdNotDeleted(source.getId())) {
      copies.put(epic.getId(),
          epicRepository.save(Epic.builder().name(epic.getName()).description(epic.getDescription())
              .status(EpicStatus.DRAFT).color(epic.getColor()).project(target).priority(epic.getPriority())
              .sortOrder(epic.getSortOrder()).build()));
    }
    return copies;
  }

  private Map<Long, Pitch> copyPitches(Project source, Project target, Map<Long, Epic> epics) {
    Map<Long, Pitch> copies = new HashMap<>();
    List<Pitch> originals = new ArrayList<>(pitchRepository.findByProjectIdNotDeleted(source.getId()));
    originals.sort(Comparator.comparing(Pitch::getId));
    for (Pitch pitch : originals) {
      if (pitch.getStatus() == PitchStatus.CANCELLED || pitch.getStatus() == PitchStatus.CIRCUIT_BREAKER) {
        continue;
      }
      // Shaped work stays shaped; nothing stays bet, started or finished
      PitchStatus status = pitch.getStatus() == PitchStatus.IDEA || pitch.getStatus() == PitchStatus.DRAFT
          ? pitch.getStatus()
          : PitchStatus.SHAPED;
      copies.put(pitch.getId(),
          pitchRepository.save(Pitch.builder().title(pitch.getTitle()).description(pitch.getDescription())
              .appetiteDays(pitch.getAppetiteDays()).problemStatement(pitch.getProblemStatement())
              .solution(pitch.getSolution()).rabbitHoles(pitch.getRabbitHoles()).risks(pitch.getRisks())
              .noGos(pitch.getNoGos()).wireframeLinks(pitch.getWireframeLinks()).project(target).status(status)
              .epic(pitch.getEpic() == null ? null : epics.get(pitch.getEpic().getId()))
              .priority(pitch.getPriority()).sortOrder(pitch.getSortOrder())
              .tags(new HashSet<>(pitch.getTags())).build()));
    }
    return copies;
  }

  private void copyTasks(Project source, Project target, Map<Long, Epic> epics, Map<Long, Pitch> pitches) {
    // Kanban keeps every card on its one continuous cycle; other types start unscheduled
    Cycle cycle = target.getProjectType() == ProjectType.KANBAN
        ? cycleRepository.findByProjectIdAndIsActiveTrue(target.getId()).stream().findFirst().orElse(null)
        : null;

    List<Task> originals = new ArrayList<>(taskRepository.findByProjectIdNotDeleted(source.getId()));
    originals.sort(Comparator.comparing(Task::getId));
    Map<Long, Task> copies = new LinkedHashMap<>();
    for (Task task : originals) {
      if (task.getStatus() == TaskStatus.CANCELLED) {
        continue;
      }
      copies.put(task.getId(),
          taskRepository.save(Task.builder().title(task.getTitle()).description(task.getDescription())
              .status(TaskStatus.BACKLOG).priority(task.getPriority()).category(task.getCategory())
              .sortOrder(task.getSortOrder()).estimateHours(task.getEstimateHours()).storyPoints(task.getStoryPoints())
              .tags(task.getTags()).project(target).cycle(cycle)
              .epic(task.getEpic() == null ? null : epics.get(task.getEpic().getId()))
              .pitch(task.getPitch() == null ? null : pitches.get(task.getPitch().getId())).build()));
    }

    for (Task task : originals) {
      Task copy = copies.get(task.getId());
      if (copy == null) {
        continue;
      }
      if (task.getParentTask() != null) {
        // A subtask whose parent was not copied becomes a top-level task
        copy.setParentTask(copies.get(task.getParentTask().getId()));
      }
      if (copy.getPitch() != null && copy.getParentTask() == null) {
        hillChartPointRepository.save(HillChartPoint.builder().pitch(copy.getPitch()).scope(copy.getTitle())
            .description(copy.getDescription() != null ? copy.getDescription() : copy.getTitle()).position(0)
            .linkedTask(copy).autoProgressEnabled(true).build());
      }
    }
  }
}
