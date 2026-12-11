package com.github.farzadsedaghatbin.shipflow.service;

import com.github.farzadsedaghatbin.shipflow.dto.BulkCreateTaskRequest;
import com.github.farzadsedaghatbin.shipflow.dto.BulkCreateTaskResult;
import com.github.farzadsedaghatbin.shipflow.dto.BulkTaskUpdateRequest;
import com.github.farzadsedaghatbin.shipflow.dto.BulkUpdateResult;
import com.github.farzadsedaghatbin.shipflow.dto.CreateTaskRequest;
import com.github.farzadsedaghatbin.shipflow.dto.ReorderRequest;
import com.github.farzadsedaghatbin.shipflow.dto.TaskAttachmentDTO;
import com.github.farzadsedaghatbin.shipflow.dto.TaskDTO;
import com.github.farzadsedaghatbin.shipflow.dto.TaskDependencyDTO;
import com.github.farzadsedaghatbin.shipflow.dto.TaskStatisticsDTO;
import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Cycle;
import com.github.farzadsedaghatbin.shipflow.entity.Epic;
import com.github.farzadsedaghatbin.shipflow.entity.HillChartPoint;
import com.github.farzadsedaghatbin.shipflow.entity.Person;
import com.github.farzadsedaghatbin.shipflow.entity.Pitch;
import com.github.farzadsedaghatbin.shipflow.entity.Release;
import com.github.farzadsedaghatbin.shipflow.entity.Task;
import com.github.farzadsedaghatbin.shipflow.entity.TaskCycleHistory;
import com.github.farzadsedaghatbin.shipflow.entity.TaskDependency;
import com.github.farzadsedaghatbin.shipflow.entity.Team;
import com.github.farzadsedaghatbin.shipflow.entity.User;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.enums.BulkAction;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ProjectType;
import com.github.farzadsedaghatbin.shipflow.entity.enums.PermissionType;
import com.github.farzadsedaghatbin.shipflow.entity.enums.ResourceType;
import com.github.farzadsedaghatbin.shipflow.entity.enums.TaskCategory;
import com.github.farzadsedaghatbin.shipflow.entity.enums.TaskPriority;
import com.github.farzadsedaghatbin.shipflow.entity.enums.TaskStatus;
import com.github.farzadsedaghatbin.shipflow.exception.BadRequestException;
import com.github.farzadsedaghatbin.shipflow.exception.ResourceNotFoundException;
import com.github.farzadsedaghatbin.shipflow.repository.CycleRepository;
import com.github.farzadsedaghatbin.shipflow.repository.EpicRepository;
import com.github.farzadsedaghatbin.shipflow.repository.HillChartPointRepository;
import com.github.farzadsedaghatbin.shipflow.repository.PersonRepository;
import com.github.farzadsedaghatbin.shipflow.repository.PitchRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.ReleaseRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TaskAttachmentRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TaskDependencyRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TaskRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TeamRepository;
import com.github.farzadsedaghatbin.shipflow.repository.UserRepository;
import com.github.farzadsedaghatbin.shipflow.event.TaskStatusChangedEvent;
import java.io.ByteArrayOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional
public class TaskService {

  private final TaskRepository taskRepository;
  private final TaskDependencyRepository taskDependencyRepository;
  private final CycleRepository cycleRepository;
  private final PersonRepository personRepository;
  private final UserRepository userRepository;
  private final PitchRepository pitchRepository;
  private final HillChartPointRepository hillChartPointRepository;
  private final TaskAttachmentRepository attachmentRepository;
  private final TeamRepository teamRepository;
  private final ProjectRepository projectRepository;
  private final ReleaseRepository releaseRepository;
  private final DashboardNotificationService notificationService;
  private final MessageService messageService;
  private final ApplicationEventPublisher eventPublisher;
  private final PermissionService permissionService;
  private final ProjectService projectService;
  private final ScopeProgressService scopeProgressService;
  private final ProjectPermissionService projectPermissionService;
  private final TaskCycleHistoryService taskCycleHistoryService;
  private final EpicRepository epicRepository;

  public List<TaskDTO> getAllTasks() {
    return taskRepository.findAllNotDeleted().stream().map(this::toDTO).collect(Collectors.toList());
  }

  public Page<TaskDTO> getAllTasks(Pageable pageable) {
    return taskRepository.findAllNotDeleted(pageable).map(this::toDTO);
  }

  public Page<TaskDTO> getAllTasks(TaskCategory category, Pageable pageable) {
    return getAllTasks(category, null, null, null, null, null, false, pageable);
  }

  public Page<TaskDTO> getAllTasks(TaskCategory category, List<TaskStatus> statuses, List<TaskPriority> priorities,
      List<Long> assigneeIds, List<Long> creatorIds, Long releaseId, Boolean exclude, Pageable pageable) {
    List<TaskStatus> statusList = (statuses != null && !statuses.isEmpty()) ? statuses : null;
    List<TaskPriority> priorityList = (priorities != null && !priorities.isEmpty()) ? priorities : null;
    List<Long> assigneeList = (assigneeIds != null && !assigneeIds.isEmpty()) ? assigneeIds : null;
    List<Long> creatorList = (creatorIds != null && !creatorIds.isEmpty()) ? creatorIds : null;

    if (exclude != null && exclude) {
      return taskRepository.findAllWithExclusionFilters(statusList, priorityList, assigneeList, creatorList, releaseId, pageable)
          .map(this::toDTO);
    }
    return taskRepository.findAllWithFilters(category, statusList, priorityList, assigneeList, creatorList, releaseId, pageable)
        .map(this::toDTO);
  }

  public TaskDTO getTaskById(Long id) {
    Task task = taskRepository.findByIdNotDeleted(id)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));
    TaskDTO dto = toDTO(task);
    // Attachments are only loaded for the single-task detail view to avoid N+1 on list endpoints
    dto.setAttachments(attachmentRepository.findByTaskIdOrderByCreatedAtDesc(id).stream()
        .map(a -> TaskAttachmentDTO.builder()
            .id(a.getId()).taskId(a.getTask().getId()).fileName(a.getFileName())
            .fileSize(a.getFileSize()).contentType(a.getContentType())
            .uploadedById(a.getUploadedBy() != null ? a.getUploadedBy().getId() : null)
            .uploadedByUsername(a.getUploadedBy() != null ? a.getUploadedBy().getUsername() : null)
            .createdAt(a.getCreatedAt()).build())
        .collect(Collectors.toList()));
    return dto;
  }

  public Page<TaskDTO> getTasksByCycleId(Long cycleId, Pageable pageable) {
    return taskRepository.findByCycleId(cycleId, pageable).map(this::toDTO);
  }

  public List<TaskDTO> getTasksByCycleId(Long cycleId) {
    return taskRepository.findByCycleIdOrderByPriority(cycleId).stream().map(this::toDTO)
        .collect(Collectors.toList());
  }

  public Page<TaskDTO> getTasksByCycleIdAndStatus(Long cycleId, TaskStatus status, Pageable pageable) {
    return taskRepository.findByCycleIdAndStatus(cycleId, status, pageable).map(this::toDTO);
  }

  public List<TaskDTO> getTasksByCycleIdAndStatus(Long cycleId, TaskStatus status) {
    return taskRepository.findByCycleIdAndStatus(cycleId, status).stream().map(this::toDTO)
        .collect(Collectors.toList());
  }

  public List<TaskDTO> getTasksByAssigneeId(Long assigneeId) {
    return taskRepository.findByAssigneeId(assigneeId).stream().map(this::toDTO).collect(Collectors.toList());
  }

  public List<TaskDTO> getTasksByPersonId(Long personId) {
    return taskRepository.findByPersonId(personId).stream().map(this::toDTO).collect(Collectors.toList());
  }

  /**
   * Search tasks by title or description. Minimum 3 characters required to
   * prevent performance issues with large datasets.
   */
  public Page<TaskDTO> searchTasks(String query, Pageable pageable) {
    return searchTasks(query, null, null, null, null, null, null, false, pageable);
  }

  public Page<TaskDTO> searchTasks(String query, TaskCategory category, List<TaskStatus> statuses,
      List<TaskPriority> priorities, List<Long> assigneeIds, List<Long> creatorIds, Long releaseId, Boolean exclude,
      Pageable pageable) {
    if (query == null || query.trim().length() < 3) {
      return Page.empty(pageable);
    }
    List<TaskStatus> statusList = (statuses != null && !statuses.isEmpty()) ? statuses : null;
    List<TaskPriority> priorityList = (priorities != null && !priorities.isEmpty()) ? priorities : null;
    List<Long> assigneeList = (assigneeIds != null && !assigneeIds.isEmpty()) ? assigneeIds : null;
    List<Long> creatorList = (creatorIds != null && !creatorIds.isEmpty()) ? creatorIds : null;

    if (exclude != null && exclude) {
      return taskRepository
          .searchTasksWithExclusionFilters(query.trim(), statusList, priorityList, assigneeList, creatorList,
              releaseId, pageable)
          .map(this::toDTO);
    }
    return taskRepository
        .searchTasksWithFilters(query.trim(), category, statusList, priorityList, assigneeList, creatorList,
            releaseId, pageable)
        .map(this::toDTO);
  }

  public List<TaskDTO> getTasksByPitchId(Long pitchId) {
    return taskRepository.findByPitchId(pitchId).stream().map(this::toDTO).collect(Collectors.toList());
  }

  public List<TaskDTO> getTasksByProjectId(Long projectId) {
    projectPermissionService.requireProjectAccess(projectId);
    return taskRepository.findByProjectIdNotDeleted(projectId).stream().map(this::toDTO).collect(Collectors.toList());
  }

  /**
   * Returns all top-level tasks in the product backlog for a project — tasks not yet assigned to
   * any sprint (cycle IS NULL). Used exclusively in Scrum mode sprint planning.
   */
  public List<TaskDTO> getProductBacklogTasks(Long projectId) {
    Project project = projectRepository.findById(projectId)
        .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));
    if (project.getProjectType() != ProjectType.SCRUM) {
      throw new BadRequestException(messageService.getMessage("error.task.backlog.scrum.only"));
    }
    return taskRepository.findProductBacklogTasks(projectId, ProjectType.SCRUM)
        .stream().map(this::toDTO).collect(Collectors.toList());
  }

  public Page<TaskDTO> getTasksByProjectIdPaged(Long projectId, Pageable pageable) {
    return taskRepository.findByProjectIdPaged(projectId, pageable).map(this::toDTO);
  }

  public Page<TaskDTO> getTasksByProjectIdAndCategory(Long projectId, TaskCategory category, Pageable pageable) {
    return taskRepository.findByProjectIdAndCategory(projectId, category, pageable).map(this::toDTO);
  }

  public TaskStatisticsDTO getTaskStatisticsByProjectId(Long projectId) {
    List<Task> tasks = taskRepository.findByProjectIdNotDeleted(projectId);

    long totalTasks = tasks.size();
    long backlogTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.BACKLOG).count();
    long todoTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.TODO).count();
    long inProgressTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_PROGRESS).count();
    long blockedTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.BLOCKED).count();
    long inReviewTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.IN_REVIEW).count();
    long doneTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
    long cancelledTasks = tasks.stream().filter(t -> t.getStatus() == TaskStatus.CANCELLED).count();

    double completionPercentage = totalTasks > 0 ? (doneTasks * 100.0 / totalTasks) : 0;

    return TaskStatisticsDTO.builder().totalTasks((int) totalTasks).backlogTasks((int) backlogTasks)
        .todoTasks((int) todoTasks).inProgressTasks((int) inProgressTasks).blockedTasks((int) blockedTasks)
        .inReviewTasks((int) inReviewTasks).doneTasks((int) doneTasks).cancelledTasks((int) cancelledTasks)
        .completionPercentage(Math.round(completionPercentage * 100.0) / 100.0).build();
  }

  @CacheEvict(value = "roadmap", allEntries = true)
  public TaskDTO createTask(CreateTaskRequest request) {
    // Resolve cycle and project. Resolution order:
    //  1. Explicit cycleId wins (back-compat + Kanban's hidden-cycle mechanism, untouched).
    //  2. Explicit projectId wins (SCRUM product backlog / Debt-Improvement tasks).
    //  3. Else, if pitchId is given: derive both from the pitch — cycle follows the pitch's
    //     current bet (may be null, that's fine, no cycle is required at creation anymore) and
    //     project follows the same cycle→pitch→epic fallback chain as PitchService#toDTO.
    //  4. Otherwise the task location cannot be resolved — reject.
    // No task category/project-type combination requires a cycle at creation anymore.
    Cycle cycle = null;
    Project taskProject = null;
    Pitch pitch = null;

    // Load the pitch once (if given) — reused below both for cycle/project derivation and for
    // the "set pitch on task" block further down, instead of fetching it twice.
    if (request.getPitchId() != null) {
      pitch = pitchRepository.findById(request.getPitchId()).orElseThrow(
          () -> new IllegalArgumentException("Pitch not found with id: " + request.getPitchId()));
    }

    if (request.getCycleId() != null) {
      cycle = cycleRepository.findById(request.getCycleId())
          .orElseThrow(() -> new IllegalArgumentException("Cycle not found with id: " + request.getCycleId()));
      taskProject = cycle.getProject();
    } else if (request.getProjectId() != null) {
      taskProject = projectRepository.findById(request.getProjectId())
          .orElseThrow(() -> new IllegalArgumentException("Project not found with id: " + request.getProjectId()));
    } else if (pitch != null) {
      cycle = pitch.getCycle();
      taskProject = resolvePitchProject(pitch);
      if (taskProject == null) {
        throw new BadRequestException(messageService.getMessage("error.task.pitch.no.project"));
      }
    } else {
      throw new BadRequestException("Either cycleId, projectId, or pitchId must be provided");
    }

    // Validate parent task if provided
    Task parentTask = null;
    if (request.getParentTaskId() != null) {
      parentTask = taskRepository.findById(request.getParentTaskId()).orElseThrow(
          () -> new IllegalArgumentException("Parent task not found with id: " + request.getParentTaskId()));

      // Ensure parent task belongs to the same project (handles product-backlog tasks where
      // cycle may be null — falls back to the direct project reference on either task)
      Long parentProjectId = resolveProjectId(parentTask);
      Long requestedProjectId = taskProject != null ? taskProject.getId() : null;
      if (parentProjectId != null && requestedProjectId != null
          && !parentProjectId.equals(requestedProjectId)) {
        throw new IllegalArgumentException(messageService.getMessage("error.task.parent.different.project"));
      }
    }

    // A subtask must never be created with an explicit BACKLOG status — subtasks are meant to
    // be actioned right away (see the default-status comment below).
    if (parentTask != null && request.getStatus() == TaskStatus.BACKLOG) {
      throw new BadRequestException(messageService.getMessage("error.task.subtask.backlog.invalid"));
    }

    // Subtasks are created to be worked on right away, not triaged from a backlog — default to
    // TODO instead of BACKLOG when the caller doesn't specify a status.
    TaskStatus defaultStatus = parentTask != null ? TaskStatus.TODO : TaskStatus.BACKLOG;
    // PITCH_SCOPE implies the task is part of a pitch's shaped work — only default to it when
    // the task is actually linked to a pitch. A task with no pitchId is opportunistic
    // debt/improvement work, not scoped pitch work, even when logged during a pitch's cycle.
    TaskCategory defaultCategory =
        request.getPitchId() != null ? TaskCategory.PITCH_SCOPE : TaskCategory.DEBT_IMPROVEMENT;
    Task task = Task.builder().title(request.getTitle()).description(request.getDescription()).cycle(cycle)
        .project(taskProject) // always populate direct reference for backlog queries
        .parentTask(parentTask).status(request.getStatus() != null ? request.getStatus() : defaultStatus)
        .priority(request.getPriority() != null ? request.getPriority() : TaskPriority.MEDIUM)
        .category(request.getCategory() != null ? request.getCategory() : defaultCategory)
        .estimateHours(request.getEstimateHours()).actualHours(request.getActualHours())
        .storyPoints(request.getStoryPoints())
        .dueDate(request.getDueDate()).tags(request.getTags()).build();

    Person assignee = null;
    if (request.getAssigneeId() != null) {
      assignee = personRepository.findById(request.getAssigneeId()).orElseThrow(
          () -> new IllegalArgumentException("Assignee not found with id: " + request.getAssigneeId()));
      task.setAssignee(assignee);
    }

    if (request.getPairAssigneeId() != null) {
      Person pairAssignee = personRepository.findById(request.getPairAssigneeId())
          .orElseThrow(() -> new IllegalArgumentException(
              "Pair assignee not found with id: " + request.getPairAssigneeId()));
      task.setPairAssignee(pairAssignee);
    }

    // Set pitch if provided (already loaded above); a subtask with no explicit pitchId inherits
    // its parent's pitch so it doesn't silently land in the backlog (e.g. MCP create_task
    // called with only parentTaskId).
    if (pitch != null) {
      task.setPitch(pitch);
    } else if (parentTask != null && parentTask.getPitch() != null) {
      task.setPitch(parentTask.getPitch());
    }

    // Set epic if provided (must be a live epic of the same project)
    if (request.getEpicId() != null) {
      task.setEpic(resolveEpicForProject(request.getEpicId(), taskProject != null ? taskProject.getId() : null));
    }

    // Set scope if provided
    if (request.getScopeId() != null) {
      HillChartPoint scope = hillChartPointRepository.findById(request.getScopeId()).orElseThrow(
          () -> new IllegalArgumentException("Scope not found with id: " + request.getScopeId()));
      task.setScope(scope);
    }

    // Set team if provided
    if (request.getTeamId() != null) {
      Team team = teamRepository.findById(request.getTeamId())
          .orElseThrow(
              () -> new IllegalArgumentException("Team not found with id: " + request.getTeamId()));
      task.setTeam(team);
    }

    // Set created by current user's person
    try {
      task.setCreatedBy(ensureCurrentUserPerson());
    } catch (Exception e) {
      log.warn("Task created without createdBy: {}", e.getMessage());
    }

    Task saved = taskRepository.save(task);
    taskCycleHistoryService.recordSnapshot(saved, TaskCycleHistory.ChangeSource.TASK_CREATED);

    // Auto-create hill chart scope for root tasks with pitch (Scope-Task Bridge)
    if (shouldCreateScopeAutomatically(saved)) {
      createLinkedScope(saved, request.getInitialHillPosition());
    }

    // Send notification if task is assigned during creation
    if (assignee != null && assignee.getUser() != null) {
      try {
        notificationService.notifyTaskAssignment(saved, assignee.getUser());
      } catch (Exception e) {
        log.error("Failed to send task assignment notification for task {} to user {}", saved.getId(),
            assignee.getUser().getUsername(), e);
      }
    }

    return toDTO(saved);
  }

  /**
   * Check if a scope should be auto-created for this task (Scope-Task Bridge).
   * The decision is owned entirely by the backend, derived from the task's own
   * state — clients cannot suppress it. Scope is created when:
   * - Task has a pitch association
   * - Task has no parent (is a root task)
   * - Task isn't already linked to an explicit scope
   */
  private boolean shouldCreateScopeAutomatically(Task task) {
    boolean hasPitch = task.getPitch() != null;
    boolean isRootTask = task.getParentTask() == null;
    boolean noExistingScope = task.getScope() == null;

    return hasPitch && isRootTask && noExistingScope;
  }

  /**
   * Create a hill chart scope linked to the given task.
   */
  private void createLinkedScope(Task task, Integer initialPosition) {
    // Derive the starting position from the task's status when not explicitly set,
    // so a task created as IN_PROGRESS/DONE lands at the right spot on the hill
    // instead of being pinned at 0.
    int position = initialPosition != null ? initialPosition
        : scopeProgressService.calculatePositionFromTask(task);

    HillChartPoint scope = HillChartPoint.builder()
        .pitch(task.getPitch())
        .scope(task.getTitle())
        .description(task.getDescription() != null ? task.getDescription() : task.getTitle())
        .position(position)
        .linkedTask(task)
        .autoProgressEnabled(true)
        .build();

    HillChartPoint savedScope = hillChartPointRepository.save(scope);
    log.info("Auto-created hill chart scope {} for task {} (pitch {})",
        savedScope.getId(), task.getId(), task.getPitch() != null ? task.getPitch().getId() : "null");
  }

  @CacheEvict(value = "roadmap", allEntries = true)
  public TaskDTO updateTask(Long id, CreateTaskRequest request) {
    Task task = taskRepository.findByIdNotDeleted(id)
        .orElseThrow(() -> new IllegalArgumentException("Task not found with id: " + id));

    // Track old values for notification purposes
    Person oldAssignee = task.getAssignee();
    TaskStatus oldStatus = task.getStatus();
    TaskPriority oldPriority = task.getPriority();
    Long oldPitchId = task.getPitch() != null ? task.getPitch().getId() : null;
    // Set when this request changes task.cycle — either an explicit cycleId, or (below) a
    // pitchId re-point that re-derives the cycle. Both record one MANUAL_CYCLE_CHANGE snapshot
    // after save; they're mutually exclusive by construction (the pitch-rederivation branch
    // only runs when no explicit cycleId was given).
    boolean cycleChangedManually = false;

    // Handle cycle changes first — so parent-task validation uses the correct cycle
    if (request.getCycleId() != null
        && (task.getCycle() == null || !request.getCycleId().equals(task.getCycle().getId()))) {
      Cycle newCycle = cycleRepository.findById(request.getCycleId())
          .orElseThrow(() -> new IllegalArgumentException(
              "Cycle not found with id: " + request.getCycleId()));
      task.setCycle(newCycle);
      task.setProject(newCycle.getProject());
      cycleChangedManually = true;
      // Clear parent task if it now belongs to a different cycle
      if (task.getParentTask() != null
          && task.getParentTask().getCycle() != null
          && !task.getParentTask().getCycle().getId().equals(request.getCycleId())) {
        task.setParentTask(null);
      }
    }

    // Validate and update parent task if changed
    if (request.getParentTaskId() != null) {
      if (!request.getParentTaskId().equals(task.getParentTask() != null ? task.getParentTask().getId() : null)) {
        Task parentTask = taskRepository.findById(request.getParentTaskId())
            .orElseThrow(() -> new IllegalArgumentException(
                "Parent task not found with id: " + request.getParentTaskId()));

        // Prevent circular references
        if (isCircularReference(task, parentTask)) {
          throw new IllegalArgumentException(messageService.getMessage("error.task.circular.reference"));
        }

        // Ensure parent task belongs to the same project. Fail closed: if either project
        // reference is missing, the relationship cannot be safely validated and must be rejected.
        Long taskProjectId = resolveProjectId(task);
        Long parentProjectId = resolveProjectId(parentTask);
        if (taskProjectId == null || parentProjectId == null) {
          throw new IllegalArgumentException("Cannot validate parent task: project reference missing");
        }
        if (!taskProjectId.equals(parentProjectId)) {
          throw new IllegalArgumentException(messageService.getMessage("error.task.parent.different.project"));
        }

        task.setParentTask(parentTask);
      }
    } else {
      task.setParentTask(null);
    }

    task.setTitle(request.getTitle());
    task.setDescription(request.getDescription());

    // A subtask must never be moved to BACKLOG — subtasks are meant to be actioned right
    // away. task.getParentTask() reflects the parent as resolved by the block above, so this
    // also catches a task being turned into a subtask in the same request.
    if (request.getStatus() == TaskStatus.BACKLOG && task.getParentTask() != null) {
      throw new BadRequestException(messageService.getMessage("error.task.subtask.backlog.invalid"));
    }

    if (request.getStatus() != null) {
      task.setStatus(request.getStatus());

      // Track completion time
      if (request.getStatus() == TaskStatus.DONE && oldStatus != TaskStatus.DONE) {
        task.setCompletedAt(LocalDateTime.now());
      } else if (request.getStatus() != TaskStatus.DONE) {
        task.setCompletedAt(null);
      }
    }

    if (request.getPriority() != null) {
      task.setPriority(request.getPriority());
    }

    if (request.getCategory() != null) {
      task.setCategory(request.getCategory());
    }

    task.setEstimateHours(request.getEstimateHours());
    task.setActualHours(request.getActualHours());
    // Written unconditionally: null means "clear the estimate". This PUT endpoint is a full
    // replacement, and its sole UI caller (BacklogTaskDialog) always includes the field.
    // Partial-update callers (status-only, priority-only, sprint-planning moves) use their own
    // dedicated PATCH endpoints which do not touch storyPoints.
    task.setStoryPoints(request.getStoryPoints());
    task.setDueDate(request.getDueDate());
    task.setTags(request.getTags());

    // Handle assignee changes
    Person newAssignee = null;
    if (request.getAssigneeId() != null) {
      newAssignee = personRepository.findById(request.getAssigneeId()).orElseThrow(
          () -> new IllegalArgumentException("Assignee not found with id: " + request.getAssigneeId()));
      task.setAssignee(newAssignee);
    } else {
      task.setAssignee(null);
    }

    // Handle pitch changes
    if (request.getPitchId() != null) {
      Pitch pitch = pitchRepository.findById(request.getPitchId()).orElseThrow(
          () -> new IllegalArgumentException("Pitch not found with id: " + request.getPitchId()));
      task.setPitch(pitch);

      // Re-derive cycle/project from the new pitch when the pitch actually changed and no
      // explicit cycleId was given in this same request — otherwise re-pointing a task to a
      // different pitch would leave it pointing at a stale cycle from the old pitch.
      boolean pitchChanged = !request.getPitchId().equals(oldPitchId);
      if (pitchChanged && request.getCycleId() == null) {
        Project rederivedProject = resolvePitchProject(pitch);
        if (rederivedProject == null) {
          throw new BadRequestException(messageService.getMessage("error.task.pitch.no.project"));
        }
        task.setCycle(pitch.getCycle());
        task.setProject(rederivedProject);
        cycleChangedManually = true;
      }
    } else {
      task.setPitch(null);
    }

    // Handle scope changes
    if (request.getScopeId() != null) {
      HillChartPoint scope = hillChartPointRepository.findById(request.getScopeId()).orElseThrow(
          () -> new IllegalArgumentException("Scope not found with id: " + request.getScopeId()));
      task.setScope(scope);
    } else {
      task.setScope(null);
    }

    if (request.getPairAssigneeId() != null) {
      Person pairAssignee = personRepository.findById(request.getPairAssigneeId())
          .orElseThrow(() -> new IllegalArgumentException(
              "Pair assignee not found with id: " + request.getPairAssigneeId()));
      task.setPairAssignee(pairAssignee);
    } else {
      task.setPairAssignee(null);
    }

    // Handle team changes
    if (request.getTeamId() != null) {
      Team team = teamRepository.findById(request.getTeamId())
          .orElseThrow(
              () -> new IllegalArgumentException("Team not found with id: " + request.getTeamId()));
      task.setTeam(team);
    } else {
      task.setTeam(null);
    }

    // Epic: only changes when explicitly provided (null = leave unchanged; unlink via setTaskEpic)
    if (request.getEpicId() != null) {
      task.setEpic(resolveEpicForProject(request.getEpicId(), resolveProjectId(task)));
    }

    Task saved = taskRepository.save(task);

    // Record one cycle-history snapshot when this update changed the task's cycle (either
    // directly via cycleId, or indirectly via a pitch re-point that re-derived the cycle).
    if (cycleChangedManually) {
      taskCycleHistoryService.recordSnapshot(saved, TaskCycleHistory.ChangeSource.MANUAL_CYCLE_CHANGE);
    }

    // Send notifications after save
    try {
      // Check if assignee changed
      if (hasAssigneeChanged(oldAssignee, newAssignee)) {
        if (oldAssignee != null && newAssignee != null) {
          // Reassignment
          notificationService.notifyTaskReassignment(saved, oldAssignee.getUser(), newAssignee.getUser());
        } else if (newAssignee != null) {
          // New assignment
          notificationService.notifyTaskAssignment(saved, newAssignee.getUser());
        }
      }

      // Check if status changed
      if (request.getStatus() != null && !request.getStatus().equals(oldStatus)) {
        notificationService.notifyTaskStatusChange(saved, oldStatus, request.getStatus());

        // Publish task status changed event for scope progress sync
        publishTaskStatusChangedEvent(saved, oldStatus, request.getStatus());
        taskCycleHistoryService.recordSnapshot(saved, TaskCycleHistory.ChangeSource.STATUS_CHANGE);
      }

      // Check if priority changed to high
      if (request.getPriority() != null && !request.getPriority().equals(oldPriority)) {
        notificationService.notifyTaskPriorityChange(saved, request.getPriority());
      }
    } catch (Exception e) {
      log.error("Failed to send task update notifications for task {}", saved.getId(), e);
    }

    return toDTO(saved);
  }

  private boolean hasAssigneeChanged(Person oldAssignee, Person newAssignee) {
    if (oldAssignee == null && newAssignee == null) {
      return false;
    }
    if (oldAssignee == null || newAssignee == null) {
      return true;
    }
    return !oldAssignee.getId().equals(newAssignee.getId());
  }

  /**
   * Assigns a task to a cycle (sprint) or moves it to the product backlog. Only the cycleId is
   * changed — all other task fields are left untouched, preventing accidental data loss from
   * partial-update callers such as SprintPlanningPage.
   *
   * <p>This endpoint is methodology-aware:
   * <ul>
   *   <li><b>SCRUM</b>: moving to a sprint or to the product backlog (cycleId=null).
   *   <li><b>SHAPE_UP</b>: re-assigning a task between cycles (cycleId must not be null).
   *   <li><b>KANBAN</b>: typically has a single cycle; re-assignment is allowed but rarely used.
   * </ul>
   * Moving to the backlog (cycleId=null) is restricted to SCRUM projects only.
   *
   * @param taskId the ID of the task to reassign
   * @param cycleId the target cycle ID, or null to move the task to the product backlog
   * @return the updated task DTO
   */
  public TaskDTO assignTaskToCycle(Long taskId, Long cycleId) {
    Task task =
        taskRepository
            .findByIdNotDeleted(taskId)
            .orElseThrow(
                () -> new ResourceNotFoundException("Task not found with id: " + taskId));

    // Enforce project-scope authorization on the task's current project.
    // Fail closed: if the project cannot be determined, reject the request rather than silently
    // skipping authorization. This mirrors the "project reference missing" pattern in updateTask.
    Long taskProjectId = resolveProjectId(task);
    if (taskProjectId == null) {
      throw new BadRequestException("Cannot reassign task: project reference missing on task " + taskId);
    }
    projectService.requireProjectAccess(taskProjectId);

    if (cycleId == null) {
      // Moving to product backlog (cycle = null) is only valid for SCRUM projects.
      // For SHAPE_UP and KANBAN projects, tasks must always belong to a cycle.
      Project taskProject = task.getProject() != null ? task.getProject()
          : (task.getCycle() != null ? task.getCycle().getProject() : null);
      if (taskProject == null || taskProject.getProjectType() != ProjectType.SCRUM) {
        throw new BadRequestException(messageService.getMessage("error.task.backlog.scrum.only"));
      }
      // Preserve project reference before clearing cycle (for legacy data that may not have it)
      if (task.getProject() == null && task.getCycle() != null) {
        task.setProject(task.getCycle().getProject());
      }
      task.setCycle(null);
    } else {
      Cycle cycle =
          cycleRepository
              .findById(cycleId)
              .orElseThrow(
                  () -> new ResourceNotFoundException("Cycle not found with id: " + cycleId));
      // Verify the target cycle belongs to an accessible project
      if (cycle.getProject() != null) {
        projectService.requireProjectAccess(cycle.getProject().getId());
      }
      // Verify the task and the target cycle belong to the SAME project
      Long cycleProjectId = cycle.getProject() != null ? cycle.getProject().getId() : null;
      if (taskProjectId != null && cycleProjectId != null && !taskProjectId.equals(cycleProjectId)) {
        throw new BadRequestException(messageService.getMessage("error.task.cross.project.move"));
      }
      task.setCycle(cycle);
      task.setProject(cycle.getProject());
      // Clear parent reference if parent is in a different cycle — prevents cross-sprint hierarchy
      if (task.getParentTask() != null) {
        Long parentCycleId = task.getParentTask().getCycle() != null ? task.getParentTask().getCycle().getId() : null;
        if (!cycleId.equals(parentCycleId)) {
          task.setParentTask(null);
        }
      }
    }

    return toDTO(taskRepository.save(task));
  }

  @CacheEvict(value = "roadmap", allEntries = true)
  public TaskDTO updateTaskStatus(Long id, TaskStatus status) {
    return updateTaskStatus(id, status, null);
  }

  /**
   * Set the target release for a task, mirroring {@code PitchService#setTargetRelease}.
   *
   * @param taskId    the task to update
   * @param releaseId the release to target
   * @return the updated task
   */
  public TaskDTO setTargetRelease(Long taskId, Long releaseId) {
    Task task = taskRepository.findByIdNotDeleted(taskId)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
    Release release = releaseRepository.findByIdNotDeleted(releaseId)
        .orElseThrow(() -> new ResourceNotFoundException("Release not found with id: " + releaseId));
    task.setTargetRelease(release);
    task.setUpdatedAt(LocalDateTime.now());
    return toDTO(taskRepository.save(task));
  }

  /**
   * Clear the target release from a task, mirroring {@code PitchService#clearTargetRelease}.
   *
   * @param taskId the task to update
   * @return the updated task
   */
  public TaskDTO clearTargetRelease(Long taskId) {
    Task task = taskRepository.findByIdNotDeleted(taskId)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
    task.setTargetRelease(null);
    task.setUpdatedAt(LocalDateTime.now());
    return toDTO(taskRepository.save(task));
  }

  /**
   * Assign (or unassign) a task without touching any other field.
   *
   * @param taskId   the task to update
   * @param personId the person to assign to, or {@code null} to clear the assignee
   * @return the updated task
   */
  public TaskDTO updateTaskAssignee(Long taskId, Long personId) {
    Task task = taskRepository.findByIdNotDeleted(taskId)
        .orElseThrow(() -> new IllegalArgumentException("Task not found with id: " + taskId));

    if (personId == null) {
      task.setAssignee(null);
    } else {
      Person assignee = personRepository.findById(personId)
          .orElseThrow(() -> new IllegalArgumentException("Person not found with id: " + personId));
      task.setAssignee(assignee);
    }

    return toDTO(taskRepository.save(task));
  }

  @CacheEvict(value = "roadmap", allEntries = true)
  public TaskDTO updateTaskStatus(Long id, TaskStatus status, String comment) {
    Task task = taskRepository.findByIdNotDeleted(id)
        .orElseThrow(() -> new IllegalArgumentException("Task not found with id: " + id));

    // A subtask must never be moved to BACKLOG — subtasks are meant to be actioned right away.
    if (status == TaskStatus.BACKLOG && task.getParentTask() != null) {
      throw new BadRequestException(messageService.getMessage("error.task.subtask.backlog.invalid"));
    }

    TaskStatus oldStatus = task.getStatus();
    task.setStatus(status);

    if (status == TaskStatus.DONE && oldStatus != TaskStatus.DONE) {
      task.setCompletedAt(LocalDateTime.now());
    } else if (status != TaskStatus.DONE) {
      task.setCompletedAt(null);
    }

    Task saved = taskRepository.save(task);

    if (comment != null && !comment.isBlank()) {
      log.info("Task {} status set to {} via public API. Comment: {}", id, status, comment);
    }

    // Publish task status changed event for scope progress sync
    if (!status.equals(oldStatus)) {
      publishTaskStatusChangedEvent(saved, oldStatus, status);
      taskCycleHistoryService.recordSnapshot(saved, TaskCycleHistory.ChangeSource.STATUS_CHANGE);
    }

    return toDTO(saved);
  }

  /**
   * Publish a task status changed event for scope progress synchronization.
   */
  private void publishTaskStatusChangedEvent(Task task, TaskStatus oldStatus, TaskStatus newStatus) {
    TaskStatusChangedEvent event = new TaskStatusChangedEvent(
        this,
        task.getId(),
        task.getPitch() != null ? task.getPitch().getId() : null,
        task.getScope() != null ? task.getScope().getId() : null,
        task.getParentTask() != null ? task.getParentTask().getId() : null,
        oldStatus,
        newStatus
    );
    eventPublisher.publishEvent(event);
    log.debug("Published TaskStatusChangedEvent for task {} (status: {} -> {})",
        task.getId(), oldStatus, newStatus);
  }

  // ========== Convert to / from subtask (Jira-style) ==========

  private static final int PARENT_CANDIDATE_LIMIT = 20;

  /**
   * Turn a task into a subtask of {@code parentTaskId}, or back into a top-level task when it is
   * null. Hierarchy is two levels deep, so a task that already has subtasks cannot become a
   * subtask, and a subtask cannot be a parent.
   *
   * <p>A subtask lives where its parent lives, so converting also moves the task into the
   * parent's cycle (and pitch, when the parent has one) and lifts it out of Backlog status
   * (subtasks are never in Backlog). A task that owns a hill-chart scope is refused rather than
   * silently orphaning the scope.
   */
  @CacheEvict(value = "roadmap", allEntries = true)
  public TaskDTO setTaskParent(Long taskId, Long parentTaskId) {
    Task task = taskRepository.findByIdNotDeleted(taskId)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
    Long projectId = resolveProjectId(task);
    if (projectId == null) {
      throw new BadRequestException("Cannot change parent: project reference missing on task " + taskId);
    }
    projectService.requireProjectAccess(projectId);

    Task oldParent = task.getParentTask();
    if (parentTaskId == null) {
      return detachFromParent(task, oldParent);
    }
    if (oldParent != null && oldParent.getId().equals(parentTaskId)) {
      return toDTO(task); // already there
    }
    if (parentTaskId.equals(taskId)) {
      throw new BadRequestException(messageService.getMessage("error.task.circular.reference"));
    }
    Task parent = taskRepository.findByIdNotDeleted(parentTaskId)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + parentTaskId));
    if (!projectId.equals(resolveProjectId(parent))) {
      throw new BadRequestException(messageService.getMessage("error.task.parent.different.project"));
    }
    if (parent.getParentTask() != null) {
      throw new BadRequestException(messageService.getMessage("error.task.parent.is.subtask"));
    }
    if (taskRepository.existsByParentTaskIdAndDeletedAtIsNull(taskId)) {
      throw new BadRequestException(messageService.getMessage("error.task.convert.has.subtasks"));
    }
    if (oldParent == null && hillChartPointRepository.findByLinkedTaskId(taskId).isPresent()) {
      throw new BadRequestException(messageService.getMessage("error.task.convert.owns.scope"));
    }

    task.setParentTask(parent);
    task.setCycle(parent.getCycle());
    if (parent.getPitch() != null) {
      task.setPitch(parent.getPitch());
    }
    if (task.getStatus() == TaskStatus.BACKLOG) {
      task.setStatus(TaskStatus.TODO);
    }
    task.setUpdatedAt(LocalDateTime.now());
    Task saved = taskRepository.save(task);
    resyncRootScope(oldParent);
    resyncRootScope(parent);
    return toDTO(saved);
  }

  private TaskDTO detachFromParent(Task task, Task oldParent) {
    if (oldParent == null) {
      return toDTO(task); // already top level
    }
    task.setParentTask(null);
    task.setUpdatedAt(LocalDateTime.now());
    Task saved = taskRepository.save(task);
    // A top-level pitch task gets its own scope, exactly as when one is created that way.
    if (shouldCreateScopeAutomatically(saved) && hillChartPointRepository.findByLinkedTaskId(saved.getId()).isEmpty()) {
      createLinkedScope(saved, null);
    }
    resyncRootScope(oldParent);
    return toDTO(saved);
  }

  /** Recompute the auto-progress of the scope a root task owns, after its subtasks changed. */
  private void resyncRootScope(Task root) {
    if (root == null) {
      return;
    }
    hillChartPointRepository.findByLinkedTaskId(root.getId()).ifPresent(scope -> {
      try {
        scopeProgressService.syncProgressIfEnabled(scope.getId());
      } catch (Exception e) {
        log.warn("Failed to resync scope {} after subtask change on task {}", scope.getId(), root.getId(), e);
      }
    });
  }

  /** Tasks that {@code taskId} could be made a subtask of (search by title or numeric id). */
  @Transactional(readOnly = true)
  public List<TaskDTO> findParentCandidates(Long taskId, String query) {
    Task task = taskRepository.findByIdNotDeleted(taskId)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
    Long projectId = requireCandidateProject(task);
    return taskRepository
        .findParentCandidates(projectId, taskId, searchText(query), searchId(query),
            org.springframework.data.domain.PageRequest.of(0, PARENT_CANDIDATE_LIMIT))
        .stream().map(this::toDTO).collect(Collectors.toList());
  }

  /** Tasks that could be added as a subtask of {@code taskId} (search by title or numeric id). */
  @Transactional(readOnly = true)
  public List<TaskDTO> findSubtaskCandidates(Long taskId, String query) {
    Task task = taskRepository.findByIdNotDeleted(taskId)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
    Long projectId = requireCandidateProject(task);
    if (task.getParentTask() != null) {
      return List.of(); // a subtask cannot have subtasks
    }
    return taskRepository
        .findSubtaskCandidates(projectId, taskId, searchText(query), searchId(query),
            org.springframework.data.domain.PageRequest.of(0, PARENT_CANDIDATE_LIMIT))
        .stream().map(this::toDTO).collect(Collectors.toList());
  }

  private Long requireCandidateProject(Task task) {
    Long projectId = resolveProjectId(task);
    if (projectId == null) {
      throw new BadRequestException("Project reference missing on task " + task.getId());
    }
    projectService.requireProjectAccess(projectId);
    return projectId;
  }

  private static String searchText(String query) {
    return query == null ? "" : query.trim().replace("#", "");
  }

  /** A numeric query also matches the task id; -1 matches nothing. */
  private static Long searchId(String query) {
    String q = searchText(query);
    try {
      return q.isEmpty() ? -1L : Long.parseLong(q);
    } catch (NumberFormatException e) {
      return -1L;
    }
  }

  /**
   * Link a task to an epic, or unlink it when {@code epicId} is null. The epic must exist, not be
   * soft-deleted, and belong to the same project as the task.
   */
  @CacheEvict(value = "roadmap", allEntries = true)
  public TaskDTO setTaskEpic(Long taskId, Long epicId) {
    Task task = taskRepository.findByIdNotDeleted(taskId)
        .orElseThrow(() -> new IllegalArgumentException("Task not found with id: " + taskId));
    task.setEpic(epicId == null ? null : resolveEpicForProject(epicId, resolveProjectId(task)));
    return toDTO(taskRepository.save(task));
  }

  /** Non-deleted tasks (root tasks and subtasks) linked to the given epic. */
  @Transactional(readOnly = true)
  public List<TaskDTO> getTasksByEpicId(Long epicId) {
    if (epicRepository.findByIdNotDeleted(epicId).isEmpty()) {
      throw new ResourceNotFoundException("Epic not found with id: " + epicId);
    }
    return taskRepository.findByEpicIdNotDeleted(epicId).stream().map(this::toDTO)
        .collect(Collectors.toList());
  }

  private Epic resolveEpicForProject(Long epicId, Long projectId) {
    Epic epic = epicRepository.findByIdNotDeleted(epicId)
        .orElseThrow(() -> new IllegalArgumentException("Epic not found with id: " + epicId));
    Long epicProjectId = epic.getProject() != null ? epic.getProject().getId() : null;
    if (projectId == null || epicProjectId == null || !epicProjectId.equals(projectId)) {
      throw new IllegalArgumentException("Epic " + epicId + " does not belong to the task's project");
    }
    return epic;
  }

  public TaskDTO updateTaskPriority(Long id, TaskPriority priority) {
    Task task = taskRepository.findByIdNotDeleted(id)
        .orElseThrow(() -> new IllegalArgumentException("Task not found with id: " + id));

    task.setPriority(priority);
    Task saved = taskRepository.save(task);
    return toDTO(saved);
  }

  /**
   * Dedicated endpoint for updating story points only. Accepts {@code null} to explicitly clear
   * the estimate. Using a targeted PATCH instead of the full updateTask path prevents accidental
   * data loss: callers (e.g. SprintPlanningPage inline SP editor) do not need to send the full
   * task payload.
   */
  public TaskDTO updateStoryPoints(Long id, Integer storyPoints) {
    Task task = taskRepository.findByIdNotDeleted(id)
        .orElseThrow(() -> new IllegalArgumentException("Task not found with id: " + id));
    // Enforce project-scope access — consistent with assignTaskToCycle and other PATCH endpoints
    Long projectId = resolveProjectId(task);
    if (projectId == null) {
      throw new BadRequestException("Cannot update story points: project reference missing on task " + id);
    }
    projectService.requireProjectAccess(projectId);
    task.setStoryPoints(storyPoints);
    return toDTO(taskRepository.save(task));
  }

  // ========== Bulk operations ==========

  /**
   * Apply a single action to a list of tasks in one transaction.
   *
   * <p>All task IDs must belong to the same project; if they span multiple projects the whole
   * request is rejected. Task IDs that are not found or are already soft-deleted are reported as
   * failures. Per-task errors are collected so partial-success results are visible to the caller.
   *
   * <p>The DELETE action additionally requires {@code BACKLOG DELETE} permission because the
   * endpoint is protected with the weaker {@code BACKLOG UPDATE} permission only.
   */
  @Transactional
  public BulkUpdateResult bulkUpdate(BulkTaskUpdateRequest request) {
    // Fix #1: enforce DELETE permission when the action is DELETE
    if (request.getAction() == BulkAction.DELETE
        && !permissionService.hasPermission(ResourceType.BACKLOG, PermissionType.DELETE)) {
      throw new AccessDeniedException("BACKLOG DELETE permission is required to bulk-delete tasks");
    }

    // Load tasks and partition into found-and-active vs missing/deleted
    List<Task> allLoaded = taskRepository.findAllById(request.getTaskIds());
    Set<Long> loadedIds =
        allLoaded.stream().map(Task::getId).collect(Collectors.toSet());

    List<String> errors = new ArrayList<>();

    // Fix #2: report missing or deleted IDs explicitly rather than silently dropping them
    for (Long requestedId : request.getTaskIds()) {
      if (!loadedIds.contains(requestedId)) {
        errors.add("Task " + requestedId + ": not found");
      }
    }
    for (Task t : allLoaded) {
      if (t.getDeletedAt() != null) {
        errors.add("Task " + t.getId() + ": already deleted");
      }
    }

    List<Task> tasks =
        allLoaded.stream().filter(t -> t.getDeletedAt() == null).collect(Collectors.toList());

    if (tasks.isEmpty()) {
      return BulkUpdateResult.builder()
          .successCount(0)
          .failureCount(errors.size())
          .errors(errors)
          .build();
    }

    // Validate all active tasks belong to the same project. Uses resolveProjectId (cycle's
    // project, falling back to the task's direct project reference) rather than assuming
    // t.getCycle() is non-null — cycle-less PITCH_SCOPE tasks (not yet bet on a cycle) are now
    // common, and a raw t.getCycle().getProject().getId() NPEs on them.
    Set<Long> projectIds =
        tasks.stream()
            .map(this::resolveProjectId)
            .collect(Collectors.toSet());
    if (projectIds.size() > 1) {
      throw new IllegalArgumentException("All tasks must belong to the same project");
    }

    int successCount = 0;

    for (Task task : tasks) {
      try {
        applyBulkAction(task, request.getAction(), request.getValue());
        successCount++;
      } catch (Exception e) {
        errors.add("Task " + task.getId() + ": " + e.getMessage());
      }
    }

    return BulkUpdateResult.builder()
        .successCount(successCount)
        .failureCount(errors.size())
        .errors(errors)
        .build();
  }

  /**
   * Create multiple tasks under a single cycle (and optionally a pitch) in one transaction, e.g.
   * from a batch of accepted AI task suggestions.
   *
   * <p>Each suggestion is converted into a {@link CreateTaskRequest} (forcing {@code pitchId} and
   * {@code cycleId} from the request) and delegated to {@link #createTask(CreateTaskRequest)} so
   * it gets the same validation, auto-assigned-pitch-inherits, and hill-chart scope auto-creation
   * as a single manual task creation. Per-task failures are collected so partial-success results
   * are visible to the caller, mirroring {@link #bulkUpdate(BulkTaskUpdateRequest)}.
   *
   * <p>Category follows {@code pitchId}: present means the tasks are shaped pitch work ({@code
   * PITCH_SCOPE}); absent means opportunistic work not tied to a pitch (e.g. Scrum
   * sprint-suggested tasks), reusing {@code DEBT_IMPROVEMENT} rather than a dedicated taxonomy
   * value — see the 2026-07-27 Architectural Decisions Log entry in CLAUDE.md.
   */
  @Transactional
  public BulkCreateTaskResult bulkCreate(BulkCreateTaskRequest request) {
    List<String> errors = new ArrayList<>();
    List<TaskDTO> created = new ArrayList<>();

    TaskCategory category =
        request.getPitchId() != null ? TaskCategory.PITCH_SCOPE : TaskCategory.DEBT_IMPROVEMENT;

    for (TaskSuggestionDTO suggestion : request.getTasks()) {
      try {
        CreateTaskRequest createRequest = CreateTaskRequest.builder()
            .title(suggestion.getTitle())
            .description(suggestion.getDescription())
            .cycleId(request.getCycleId())
            .projectId(request.getCycleId() == null ? request.getProjectId() : null)
            .pitchId(request.getPitchId())
            .category(category)
            .estimateHours(suggestion.getEstimateHours())
            .build();
        created.add(createTask(createRequest));
      } catch (Exception e) {
        errors.add("Task \"" + suggestion.getTitle() + "\": " + e.getMessage());
      }
    }

    return BulkCreateTaskResult.builder()
        .successCount(created.size())
        .failureCount(errors.size())
        .errors(errors)
        .createdTasks(created)
        .build();
  }

  private void applyBulkAction(Task task, BulkAction action, String value) {
    switch (action) {
      case ASSIGN -> {
        if (value == null || value.isBlank()) {
          task.setAssignee(null);
        } else {
          Long assigneeId = Long.parseLong(value.trim());
          Person assignee =
              personRepository
                  .findById(assigneeId)
                  .orElseThrow(
                      () -> new IllegalArgumentException("Person not found: " + assigneeId));
          task.setAssignee(assignee);
        }
        taskRepository.save(task);
      }
      case CHANGE_STATUS -> {
        // Fix #4: validate value before Enum.valueOf to give a clear error message
        if (value == null || value.isBlank()) {
          throw new IllegalArgumentException("Status value must not be blank");
        }
        TaskStatus status = TaskStatus.valueOf(value.trim());
        // A subtask must never be moved to BACKLOG — subtasks are meant to be actioned
        // right away.
        if (status == TaskStatus.BACKLOG && task.getParentTask() != null) {
          throw new BadRequestException(messageService.getMessage("error.task.subtask.backlog.invalid"));
        }
        TaskStatus oldStatus = task.getStatus();
        task.setStatus(status);
        if (status == TaskStatus.DONE && oldStatus != TaskStatus.DONE) {
          task.setCompletedAt(LocalDateTime.now());
        } else if (status != TaskStatus.DONE) {
          task.setCompletedAt(null);
        }
        taskRepository.save(task);
        if (!status.equals(oldStatus)) {
          publishTaskStatusChangedEvent(task, oldStatus, status);
          taskCycleHistoryService.recordSnapshot(task, TaskCycleHistory.ChangeSource.STATUS_CHANGE);
        }
      }
      case CHANGE_PRIORITY -> {
        // Fix #4: validate value before Enum.valueOf to give a clear error message
        if (value == null || value.isBlank()) {
          throw new IllegalArgumentException("Priority value must not be blank");
        }
        task.setPriority(TaskPriority.valueOf(value.trim()));
        taskRepository.save(task);
      }
      case ADD_TAG -> {
        // Fix #3: reject tags that contain commas; use exact token match to prevent substring dupes
        if (value == null || value.isBlank()) {
          throw new IllegalArgumentException("Tag value must not be blank");
        }
        String tag = value.trim();
        if (tag.contains(",")) {
          throw new IllegalArgumentException("Tag must not contain commas: " + tag);
        }
        String existing = task.getTags();
        if (existing == null || existing.isBlank()) {
          task.setTags(tag);
        } else {
          boolean alreadyPresent =
              java.util.Arrays.stream(existing.split(","))
                  .map(String::trim)
                  .anyMatch(t -> t.equalsIgnoreCase(tag));
          if (!alreadyPresent) {
            task.setTags(existing + "," + tag);
          }
        }
        taskRepository.save(task);
      }
      case DELETE -> {
        User currentUser = getCurrentUser();
        task.setDeletedAt(LocalDateTime.now());
        task.setDeletedBy(currentUser);
        taskRepository.save(task);
        removeLinkedScope(task);
      }
      default -> throw new IllegalArgumentException("Unknown bulk action: " + action);
    }
  }

  @CacheEvict(value = "roadmap", allEntries = true)
  public void deleteTask(Long id) {
    Task task = taskRepository.findById(id)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + id));

    // Check if already deleted
    if (task.getDeletedAt() != null) {
      throw new IllegalStateException("Task is already deleted");
    }

    User currentUser = getCurrentUser();

    // Perform soft delete
    task.setDeletedAt(LocalDateTime.now());
    task.setDeletedBy(currentUser);
    taskRepository.save(task);

    removeLinkedScope(task);
  }

  /**
   * Remove the auto-created hill chart scope linked to a task once the task is deleted
   * (Scope-Task Bridge). The scope was created solely to mirror this task on the hill
   * chart, so it has no purpose once the task is gone — unlike Task, HillChartPoint has
   * no deletedAt/soft-delete of its own, so this is a real delete.
   */
  private void removeLinkedScope(Task task) {
    hillChartPointRepository.findByLinkedTaskId(task.getId()).ifPresent(scope -> {
      // Task.autoCreatedScope is the inverse side of this scope's linkedTask. If the loaded task
      // still points at the scope being deleted, Hibernate fails the flush with a
      // TransientObjectException ("persistent instance references an unsaved transient instance"),
      // so the delete came back as "unexpected error". Drop the reference first.
      if (task.getAutoCreatedScope() == scope) {
        task.setAutoCreatedScope(null);
      }
      if (task.getScope() == scope) {
        task.setScope(null);
      }
      hillChartPointRepository.delete(scope);
    });
  }

  public TaskStatisticsDTO getTaskStatisticsByCycleId(Long cycleId) {
    Cycle cycle = cycleRepository.findById(cycleId)
        .orElseThrow(() -> new IllegalArgumentException("Cycle not found with id: " + cycleId));

    int totalTasks = taskRepository.countByCycleId(cycleId);
    int backlogTasks = taskRepository.countByCycleIdAndStatus(cycleId, TaskStatus.BACKLOG);
    int todoTasks = taskRepository.countByCycleIdAndStatus(cycleId, TaskStatus.TODO);
    int inProgressTasks = taskRepository.countByCycleIdAndStatus(cycleId, TaskStatus.IN_PROGRESS);
    int blockedTasks = taskRepository.countByCycleIdAndStatus(cycleId, TaskStatus.BLOCKED);
    int inReviewTasks = taskRepository.countByCycleIdAndStatus(cycleId, TaskStatus.IN_REVIEW);
    int doneTasks = taskRepository.countByCycleIdAndStatus(cycleId, TaskStatus.DONE);
    int cancelledTasks = taskRepository.countByCycleIdAndStatus(cycleId, TaskStatus.CANCELLED);

    Double totalEstimateHours = taskRepository.getTotalEstimateHoursByCycleId(cycleId);
    Double totalActualHours = taskRepository.getTotalActualHoursByCycleId(cycleId);
    int distinctAssignees = taskRepository.countDistinctAssigneesByCycleId(cycleId);

    double completionPercentage = totalTasks > 0 ? (double) doneTasks / totalTasks * 100 : 0.0;

    double avgTasksPerPerson = distinctAssignees > 0 ? (double) totalTasks / distinctAssignees : 0.0;

    return TaskStatisticsDTO.builder().cycleId(cycleId).cycleName(cycle.getName()).totalTasks(totalTasks)
        .backlogTasks(backlogTasks).todoTasks(todoTasks).inProgressTasks(inProgressTasks)
        .blockedTasks(blockedTasks).inReviewTasks(inReviewTasks).doneTasks(doneTasks)
        .cancelledTasks(cancelledTasks).completionPercentage(Math.round(completionPercentage * 100.0) / 100.0)
        .totalEstimateHours(totalEstimateHours != null ? totalEstimateHours : 0.0)
        .totalActualHours(totalActualHours != null ? totalActualHours : 0.0)
        .avgTasksPerPerson(Math.round(avgTasksPerPerson * 100.0) / 100.0).build();
  }

  // ========== Methods for current user's tasks ==========

  private Person getCurrentUserPerson() {
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    User user = userRepository.findByUsernameWithPerson(username)
        .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

    if (user.getPerson() == null) {
      throw new IllegalArgumentException(messageService.getMessage("error.user.no.person.profile"));
    }

    return user.getPerson();
  }

  /**
   * Returns the caller's Person, creating and linking one when the account has none. Without
   * this a task created by such a user was stored with no creator at all and could never be
   * found by the Creator filter.
   */
  private Person ensureCurrentUserPerson() {
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    User user = userRepository.findByUsernameWithPerson(username)
        .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));
    if (user.getPerson() != null) {
      return user.getPerson();
    }
    Person person = (user.getEmail() == null ? java.util.Optional.<Person>empty()
        : personRepository.findByEmail(user.getEmail()))
        // Never take a person who already has an account; person emails are unique.
        .filter(p -> userRepository.findAllByPersonId(p.getId()).isEmpty())
        .orElseGet(() -> personRepository.save(Person.builder().name(user.getUsername())
            .email(user.getEmail() != null && personRepository.findByEmail(user.getEmail()).isEmpty()
                ? user.getEmail()
                : null)
            .isActive(true).build()));
    user.setPerson(person);
    userRepository.save(user);
    return person;
  }

  private User getCurrentUser() {
    String username = SecurityContextHolder.getContext().getAuthentication().getName();
    return userRepository.findByUsername(username)
        .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));
  }

  public List<TaskDTO> getMyTasks() {
    Person person = getCurrentUserPerson();
    return taskRepository.findByPersonId(person.getId()).stream().map(this::toDTO).collect(Collectors.toList());
  }

  public Page<TaskDTO> getMyTasks(Pageable pageable) {
    Person person = getCurrentUserPerson();
    Page<Task> tasks = taskRepository.findByPersonId(person.getId(), pageable);
    return tasks.map(this::toDTO);
  }

  public Page<TaskDTO> getMyTasks(TaskCategory category, Pageable pageable) {
    return getMyTasks(category, null, null, null, null, null, false, pageable);
  }

  public Page<TaskDTO> getMyTasks(TaskCategory category, List<TaskStatus> statuses, List<TaskPriority> priorities,
      List<Long> assigneeIds, List<Long> creatorIds, Long releaseId, Boolean exclude, Pageable pageable) {
    Person person = getCurrentUserPerson();
    List<TaskStatus> statusList = (statuses != null && !statuses.isEmpty()) ? statuses : null;
    List<TaskPriority> priorityList = (priorities != null && !priorities.isEmpty()) ? priorities : null;
    List<Long> assigneeList = (assigneeIds != null && !assigneeIds.isEmpty()) ? assigneeIds : null;
    List<Long> creatorList = (creatorIds != null && !creatorIds.isEmpty()) ? creatorIds : null;

    if (exclude != null && exclude) {
      return taskRepository
          .findByPersonIdWithExclusionFilters(person.getId(), statusList, priorityList, assigneeList, creatorList,
              releaseId, pageable)
          .map(this::toDTO);
    }
    return taskRepository
        .findByPersonIdWithFilters(person.getId(), category, statusList, priorityList, assigneeList, creatorList,
            releaseId, pageable)
        .map(this::toDTO);
  }

  public Page<TaskDTO> getMyTasksByCycle(Long cycleId, Pageable pageable) {
    Person person = getCurrentUserPerson();
    return taskRepository.findByCycleIdAndPersonId(cycleId, person.getId(), pageable).map(this::toDTO);
  }

  public Page<TaskDTO> getMyTasksByCycle(Long cycleId, TaskCategory category, Pageable pageable) {
    return getMyTasksByCycle(cycleId, category, null, null, null, null, null, false, pageable);
  }

  public Page<TaskDTO> getMyTasksByCycle(Long cycleId, TaskCategory category, List<TaskStatus> statuses,
      List<TaskPriority> priorities, List<Long> assigneeIds, List<Long> creatorIds, Long releaseId, Boolean exclude,
      Pageable pageable) {
    Person person = getCurrentUserPerson();
    List<TaskStatus> statusList = (statuses != null && !statuses.isEmpty()) ? statuses : null;
    List<TaskPriority> priorityList = (priorities != null && !priorities.isEmpty()) ? priorities : null;
    List<Long> assigneeList = (assigneeIds != null && !assigneeIds.isEmpty()) ? assigneeIds : null;
    List<Long> creatorList = (creatorIds != null && !creatorIds.isEmpty()) ? creatorIds : null;

    if (exclude != null && exclude) {
      return taskRepository
          .findByCycleIdAndPersonIdWithExclusionFilters(cycleId, person.getId(), statusList, priorityList,
              assigneeList, creatorList, releaseId, pageable)
          .map(this::toDTO);
    }
    return taskRepository
        .findByCycleIdAndPersonIdWithFilters(cycleId, person.getId(), category, statusList, priorityList,
            assigneeList, creatorList, releaseId, pageable)
        .map(this::toDTO);
  }

  public List<TaskDTO> getMyTasksByCycle(Long cycleId) {
    Person person = getCurrentUserPerson();
    return taskRepository.findByCycleIdAndPersonId(cycleId, person.getId()).stream().map(this::toDTO)
        .collect(Collectors.toList());
  }

  // ========== Multi-filter methods ==========

  public Page<TaskDTO> getTasksWithFilters(Long cycleId, List<TaskStatus> statuses, List<TaskPriority> priorities,
      List<Long> assigneeIds, List<Long> creatorIds, Long releaseId, TaskCategory category, Boolean exclude, Pageable pageable) {

    // Convert empty lists to null for the query
    List<TaskStatus> statusList = (statuses != null && !statuses.isEmpty()) ? statuses : null;
    List<TaskPriority> priorityList = (priorities != null && !priorities.isEmpty()) ? priorities : null;
    List<Long> assigneeList = (assigneeIds != null && !assigneeIds.isEmpty()) ? assigneeIds : null;
    List<Long> creatorList = (creatorIds != null && !creatorIds.isEmpty()) ? creatorIds : null;

    if (exclude != null && exclude) {
      return taskRepository
          .findByCycleIdWithExclusionFilters(cycleId, statusList, priorityList, assigneeList, creatorList, releaseId, pageable)
          .map(this::toDTO);
    } else {
      return taskRepository
          .findByCycleIdWithFilters(cycleId, statusList, priorityList, assigneeList, creatorList, category, releaseId, pageable)
          .map(this::toDTO);
    }
  }

  public Page<TaskDTO> getTasksByProjectIdWithFilters(Long projectId, List<TaskStatus> statuses,
      List<TaskPriority> priorities, List<Long> assigneeIds, List<Long> creatorIds, Long releaseId, TaskCategory category,
      Boolean exclude, Pageable pageable) {

    // Convert empty lists to null for the query
    List<TaskStatus> statusList = (statuses != null && !statuses.isEmpty()) ? statuses : null;
    List<TaskPriority> priorityList = (priorities != null && !priorities.isEmpty()) ? priorities : null;
    List<Long> assigneeList = (assigneeIds != null && !assigneeIds.isEmpty()) ? assigneeIds : null;
    List<Long> creatorList = (creatorIds != null && !creatorIds.isEmpty()) ? creatorIds : null;

    if (exclude != null && exclude) {
      return taskRepository
          .findByProjectIdWithExclusionFilters(projectId, statusList, priorityList, assigneeList, creatorList,
              releaseId, pageable)
          .map(this::toDTO);
    } else {
      return taskRepository
          .findByProjectIdWithFilters(projectId, statusList, priorityList, assigneeList, creatorList, category,
              releaseId, pageable)
          .map(this::toDTO);
    }
  }

  // ========== CSV Export ==========

  @Transactional(readOnly = true)
  public byte[] exportTasksCsv(Long projectId, Long cycleId, List<TaskStatus> statuses,
      List<TaskPriority> priorities, List<Long> assigneeIds, List<Long> creatorIds, Long releaseId, TaskCategory category) {

    List<TaskStatus> statusList = (statuses != null && !statuses.isEmpty()) ? statuses : null;
    List<TaskPriority> priorityList = (priorities != null && !priorities.isEmpty()) ? priorities : null;
    List<Long> assigneeList = (assigneeIds != null && !assigneeIds.isEmpty()) ? assigneeIds : null;
    List<Long> creatorList = (creatorIds != null && !creatorIds.isEmpty()) ? creatorIds : null;

    List<Task> tasks;
    if (cycleId != null) {
      tasks = taskRepository
          .findByCycleIdWithFilters(cycleId, statusList, priorityList, assigneeList, creatorList, category,
              releaseId, Pageable.unpaged())
          .getContent()
          .stream()
          .filter(t -> t.getDeletedAt() == null)
          .collect(Collectors.toList());
    } else {
      tasks = taskRepository
          .findByProjectIdWithFilters(projectId, statusList, priorityList, assigneeList, creatorList, category,
              releaseId, Pageable.unpaged())
          .getContent();
    }

    try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter writer =
            new PrintWriter(new OutputStreamWriter(baos, StandardCharsets.UTF_8))) {

      writer.println(
          "ID,Title,Status,Priority,Assignee,Creator,Pitch,Cycle,Estimate(h),Actual(h),Tags,Created,Updated");

      DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
      for (Task t : tasks) {
        String tags = t.getTags() != null ? t.getTags() : "";
        writer.printf("%d,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s,%s%n",
            t.getId(),
            csvEscape(t.getTitle()),
            t.getStatus() != null ? t.getStatus().name() : "",
            t.getPriority() != null ? t.getPriority().name() : "",
            t.getAssignee() != null ? csvEscape(t.getAssignee().getName()) : "",
            t.getCreatedBy() != null ? csvEscape(t.getCreatedBy().getName()) : "",
            t.getPitch() != null ? csvEscape(t.getPitch().getTitle()) : "",
            t.getCycle() != null ? csvEscape(t.getCycle().getName()) : "",
            t.getEstimateHours() != null ? t.getEstimateHours() : "",
            t.getActualHours() != null ? t.getActualHours() : "",
            csvEscape(tags),
            t.getCreatedAt() != null ? t.getCreatedAt().format(fmt) : "",
            t.getUpdatedAt() != null ? t.getUpdatedAt().format(fmt) : "");
      }
      writer.flush();
      return baos.toByteArray();
    } catch (Exception e) {
      throw new RuntimeException("Failed to export tasks as CSV", e);
    }
  }

  private static String csvEscape(String val) {
    if (val == null || val.isEmpty()) return "";
    // Prefix formula-injection trigger characters so spreadsheet apps don't execute them
    String safe = val;
    if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
      safe = "'" + safe;
    }
    if (safe.contains(",") || safe.contains("\"") || safe.contains("\n") || safe.contains("\r")) {
      return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
    return safe;
  }

  // ========== Category-based methods ==========

  public Page<TaskDTO> getTasksByCycleIdAndCategory(Long cycleId, TaskCategory category, Pageable pageable) {
    return taskRepository.findByCycleIdAndCategoryNotDeleted(cycleId, category, pageable).map(this::toDTO);
  }

  public List<TaskDTO> getTasksByCycleIdAndCategory(Long cycleId, TaskCategory category) {
    return taskRepository.findByCycleIdNotDeleted(cycleId).stream()
        .filter(t -> category.equals(t.getCategory()))
        .map(this::toDTO).collect(Collectors.toList());
  }

  public int countTasksByCycleIdAndCategory(Long cycleId, TaskCategory category) {
    return taskRepository.countByCycleIdAndCategory(cycleId, category);
  }

  // ========== Sub-task hierarchy methods ==========

  public List<TaskDTO> getSubTasks(Long parentTaskId) {
    return taskRepository.findByParentTaskId(parentTaskId).stream().map(this::toDTO).collect(Collectors.toList());
  }

  public List<TaskDTO> getRootTasksByCycleId(Long cycleId) {
    return taskRepository.findRootTasksByCycleId(cycleId).stream().map(this::toDTO).collect(Collectors.toList());
  }

  public Page<TaskDTO> getRootTasksByCycleId(Long cycleId, Pageable pageable) {
    return taskRepository.findByCycleIdAndParentTaskIdIsNull(cycleId, pageable).map(this::toDTO);
  }

  public List<TaskDTO> getTaskTreeByCycleId(Long cycleId) {
    List<Task> rootTasks = taskRepository.findRootTasksByCycleId(cycleId);
    return rootTasks.stream().map(this::toDTOWithChildren).collect(Collectors.toList());
  }

  /** Check if setting parentTask would create a circular reference */
  private boolean isCircularReference(Task task, Task proposedParent) {
    if (task.getId().equals(proposedParent.getId())) {
      return true; // Can't be its own parent
    }

    Task current = proposedParent;
    while (current != null) {
      if (current.getId().equals(task.getId())) {
        return true; // Found a cycle
      }
      current = current.getParentTask();
    }

    return false;
  }

  private TaskDTO toDTOWithChildren(Task task) {
    TaskDTO dto = toDTO(task);
    if (task.getChildren() != null && !task.getChildren().isEmpty()) {
      List<TaskDTO> childrenDTOs = task.getChildren().stream().map(this::toDTOWithChildren)
          .collect(Collectors.toList());
      dto.setChildren(childrenDTOs);
    }
    return dto;
  }

  private TaskDTO toDTO(Task task) {
    // Dependencies are interpreted from this task's point of view: a DEPENDS_ON row makes the
    // *target* the blocker, and RELATED_TO blocks nobody. Grouping by source/target alone would
    // report related and depends-on links as blockers.
    List<TaskDependency> allDependencies = new ArrayList<>();
    if (task.getOutgoingDependencies() != null) {
      allDependencies.addAll(task.getOutgoingDependencies());
    }
    if (task.getIncomingDependencies() != null) {
      allDependencies.addAll(task.getIncomingDependencies());
    }
    TaskDependencyPerspective.Grouped dependencyView = TaskDependencyPerspective.group(task.getId(),
        allDependencies);
    List<TaskDependencyDTO> blocking = dependencyView.blocking();
    List<TaskDependencyDTO> blockedBy = dependencyView.blockedBy();
    List<TaskDependencyDTO> related = dependencyView.related();

    // Map children (subtasks) - only include basic info to avoid deep recursion
    List<TaskDTO> children = task.getChildren() != null
        ? task.getChildren().stream().map(child -> TaskDTO.builder().id(child.getId()).title(child.getTitle())
            .description(child.getDescription()).status(child.getStatus()).priority(child.getPriority())
            .category(child.getCategory()).estimateHours(child.getEstimateHours())
            .actualHours(child.getActualHours()).storyPoints(child.getStoryPoints())
            .cycleId(child.getCycle() != null ? child.getCycle().getId() : null)
            .assigneeId(child.getAssignee() != null ? child.getAssignee().getId() : null)
            .assigneeName(child.getAssignee() != null ? child.getAssignee().getName() : null)
            .parentTaskId(child.getParentTask() != null ? child.getParentTask().getId() : null)
            .parentTaskTitle(child.getParentTask() != null ? child.getParentTask().getTitle() : null)
            .dueDate(child.getDueDate()).createdAt(child.getCreatedAt()).updatedAt(child.getUpdatedAt())
            .build()).collect(Collectors.toList())
        : new ArrayList<>();

    return TaskDTO.builder().id(task.getId()).title(task.getTitle()).description(task.getDescription())
        .status(task.getStatus()).priority(task.getPriority()).category(task.getCategory())
        .sortOrder(task.getSortOrder())
        .estimateHours(task.getEstimateHours()).actualHours(task.getActualHours())
        .storyPoints(task.getStoryPoints())
        .cycleId(task.getCycle() != null ? task.getCycle().getId() : null)
        .cycleName(task.getCycle() != null ? task.getCycle().getName() : null)
        .projectId(resolveProjectId(task))
        .projectName(resolveProjectName(task))
        .projectKey(resolveProjectKey(task))
        .pitchId(task.getPitch() != null ? task.getPitch().getId() : null)
        .pitchTitle(task.getPitch() != null ? task.getPitch().getTitle() : null)
        .epicId(task.getEpic() != null ? task.getEpic().getId() : null)
        .epicName(task.getEpic() != null ? task.getEpic().getName() : null)
        .targetReleaseId(task.getTargetRelease() != null ? task.getTargetRelease().getId() : null)
        .targetReleaseName(task.getTargetRelease() != null ? task.getTargetRelease().getName() : null)
        .targetReleaseVersion(task.getTargetRelease() != null ? task.getTargetRelease().getVersion() : null)
        .scopeId(task.getScope() != null ? task.getScope().getId() : null)
        .scopeName(task.getScope() != null ? task.getScope().getScope() : null)
        .autoCreatedScopeId(getAutoCreatedScopeId(task))
        .showOnHillChart(task.isRootScope() && getAutoCreatedScopeId(task) != null)
        .teamId(task.getTeam() != null ? task.getTeam().getId() : null)
        .teamName(task.getTeam() != null ? task.getTeam().getName() : null)
        .assigneeId(task.getAssignee() != null ? task.getAssignee().getId() : null)
        .assigneeName(task.getAssignee() != null ? task.getAssignee().getName() : null)
        .assigneeAvatarUrl(task.getAssignee() != null ? task.getAssignee().getAvatarUrl() : null)
        .pairAssigneeId(task.getPairAssignee() != null ? task.getPairAssignee().getId() : null)
        .pairAssigneeName(task.getPairAssignee() != null ? task.getPairAssignee().getName() : null)
        .pairAssigneeAvatarUrl(task.getPairAssignee() != null ? task.getPairAssignee().getAvatarUrl() : null)
        .createdById(task.getCreatedBy() != null ? task.getCreatedBy().getId() : null)
        .createdByName(task.getCreatedBy() != null ? task.getCreatedBy().getName() : null)
        .parentTaskId(task.getParentTask() != null ? task.getParentTask().getId() : null)
        .parentTaskTitle(task.getParentTask() != null ? task.getParentTask().getTitle() : null)
        .parentEpicId(task.getParentTask() != null && task.getParentTask().getEpic() != null
            ? task.getParentTask().getEpic().getId() : null)
        .dueDate(task.getDueDate()).completedAt(task.getCompletedAt()).createdAt(task.getCreatedAt())
        .updatedAt(task.getUpdatedAt()).tags(task.getTags()).children(children).blockingTasks(blocking)
        .blockedByTasks(blockedBy).relatedTasks(related).blockedByCount(blockedBy.size()).isBlocked(!blockedBy.isEmpty())
        .build();
  }

  /**
   * Reorder tasks within a cycle. Validates that the new order respects
   * all BLOCKS and DEPENDS_ON dependency constraints.
   */
  @Transactional
  public void reorderTasks(ReorderRequest request) {
    // Validate: reject duplicate task IDs in the request up-front
    List<Long> ids = request.getItems().stream()
        .map(ReorderRequest.ReorderItem::getId)
        .collect(Collectors.toList());
    Set<Long> uniqueIds = new java.util.LinkedHashSet<>(ids);
    if (uniqueIds.size() != ids.size()) {
      throw new BadRequestException("Duplicate task IDs in reorder request");
    }

    Map<Long, Task> taskMap = taskRepository.findAllById(ids).stream()
        .collect(Collectors.toMap(Task::getId, t -> t));

    // Build proposed sort order map: taskId -> proposedSortOrder
    Map<Long, Integer> proposedOrder = request.getItems().stream()
        .collect(Collectors.toMap(
            ReorderRequest.ReorderItem::getId,
            ReorderRequest.ReorderItem::getSortOrder
        ));

    // Batch-load all dependencies touching any task in this batch (avoids N+1)
    List<TaskDependency> allDeps =
        taskDependencyRepository.findBySourceTaskIdInOrTargetTaskIdIn(ids, ids);

    // Validate dependency constraints using the pre-loaded dependency list
    for (TaskDependency dep : allDeps) {
      Long blockerId = TaskDependencyPerspective.blockerId(dep);
      Long blockedId = TaskDependencyPerspective.blockedId(dep);
      if (blockerId == null || blockedId == null) continue; // RELATED_TO: no ordering constraint

      Integer blockerOrder = proposedOrder.get(blockerId);
      Integer blockedOrder = proposedOrder.get(blockedId);

      // Only validate when both tasks are present in this reorder batch
      if (blockerOrder != null && blockedOrder != null) {
        if (blockerOrder >= blockedOrder) {
          Task blocker = taskMap.get(blockerId);
          Task blocked = taskMap.get(blockedId);
          String blockerTitle = blocker != null ? blocker.getTitle() : String.valueOf(blockerId);
          String blockedTitle = blocked != null ? blocked.getTitle() : String.valueOf(blockedId);
          throw new BadRequestException(
              String.format("Cannot reorder: '%s' blocks '%s' and must appear before it in the list.",
                  blockerTitle, blockedTitle)
          );
        }
      }
    }

    // Apply new sort orders
    List<Task> toSave = ids.stream()
        .filter(taskMap::containsKey)
        .map(id -> {
          Task t = taskMap.get(id);
          t.setSortOrder(proposedOrder.get(id));
          return t;
        })
        .collect(Collectors.toList());

    taskRepository.saveAll(toSave);
    log.info("Reordered {} tasks", toSave.size());
  }

  /**
   * Resolves the project ID for a task. Prefers the cycle's project (always authoritative when a
   * cycle is set) and falls back to the direct project reference for product-backlog tasks.
   */
  private Long resolveProjectId(Task task) {
    if (task.getCycle() != null && task.getCycle().getProject() != null) {
      return task.getCycle().getProject().getId();
    }
    return task.getProject() != null ? task.getProject().getId() : null;
  }

  /**
   * Resolve a pitch's project via the same fallback chain used by {@code PitchService#toDTO}:
   * cycle's project (pitch is bet on a cycle) → pitch's own direct project reference → epic's
   * project (pre-cycle pitch linked to an epic). Returns {@code null} when none resolve (pitch
   * has no cycle, no direct project, and no epic — or an epic with no project of its own).
   */
  private Project resolvePitchProject(Pitch pitch) {
    if (pitch.getCycle() != null && pitch.getCycle().getProject() != null) {
      return pitch.getCycle().getProject();
    }
    if (pitch.getProject() != null) {
      return pitch.getProject();
    }
    if (pitch.getEpic() != null && pitch.getEpic().getProject() != null) {
      return pitch.getEpic().getProject();
    }
    return null;
  }

  private String resolveProjectName(Task task) {
    if (task.getCycle() != null && task.getCycle().getProject() != null) {
      return task.getCycle().getProject().getName();
    }
    return task.getProject() != null ? task.getProject().getName() : null;
  }

  private String resolveProjectKey(Task task) {
    if (task.getCycle() != null && task.getCycle().getProject() != null) {
      return task.getCycle().getProject().getProjectKey();
    }
    return task.getProject() != null ? task.getProject().getProjectKey() : null;
  }

  /**
   * Get the auto-created scope ID for a task.
   * Uses repository query to avoid lazy loading issues.
   */
  private Long getAutoCreatedScopeId(Task task) {
    if (task.getPitch() == null || task.getParentTask() != null) {
      return null; // Not a root task with pitch
    }
    return hillChartPointRepository.findByLinkedTaskId(task.getId())
        .map(HillChartPoint::getId)
        .orElse(null);
  }

  /** Move a task (and all its subtasks) to a different project, landing in the backlog. */
  public TaskDTO moveTaskToProject(Long taskId, Long targetProjectId) {
    Task task = taskRepository.findById(taskId)
        .orElseThrow(() -> new ResourceNotFoundException("Task not found with id: " + taskId));
    Project target = projectRepository.findById(targetProjectId)
        .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + targetProjectId));

    if (task.getProject() != null && targetProjectId.equals(task.getProject().getId())) {
      throw new BadRequestException("Task is already in the target project");
    }

    moveTaskAndSubtasks(task, target);
    return toDTO(taskRepository.findById(taskId).orElseThrow());
  }

  private void moveTaskAndSubtasks(Task task, Project target) {
    task.setProject(target);
    task.setCycle(null);
    task.setPitch(null);
    task.setScope(null);
    task.setParentTask(null);
    task.setUpdatedAt(java.time.LocalDateTime.now());
    taskRepository.save(task);
    for (Task child : taskRepository.findByParentTaskId(task.getId())) {
      moveTaskAndSubtasks(child, target);
    }
  }
}
