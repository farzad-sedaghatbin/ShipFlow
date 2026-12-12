package com.github.farzadsedaghatbin.shipflow.dto;

import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionDTO;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;
import lombok.Data;

/**
 * Request body for POST /api/tasks/bulk-create — creates multiple tasks under a single cycle (and
 * optionally a pitch) in one transaction, e.g. from a batch of accepted AI task suggestions.
 *
 * <p>{@code pitchId} is optional: when present, the created tasks are pitch-scoped ({@code
 * PITCH_SCOPE}); when absent (e.g. Scrum sprint-suggested tasks with no pitch), they're created as
 * {@code DEBT_IMPROVEMENT} tasks scoped directly to the cycle. See {@link
 * com.github.farzadsedaghatbin.shipflow.service.TaskService#bulkCreate}.
 */
@Data
public class BulkCreateTaskRequest {

  private Long pitchId;

  /** Required unless {@code projectId} is given (Kanban tasks are scoped to the project). */
  private Long cycleId;

  /** Scope the created tasks directly to a project (Kanban AI suggestions). */
  private Long projectId;

  @NotEmpty(message = "At least one task is required")
  private List<TaskSuggestionDTO> tasks;
}
