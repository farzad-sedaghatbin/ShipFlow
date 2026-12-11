package com.github.farzadsedaghatbin.shipflow.controller;

import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionResponseDTO;
import com.github.farzadsedaghatbin.shipflow.service.ProjectTaskSuggestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller for AI-recommended tasks for a Kanban project.
 *
 * <p>Endpoints:
 *
 * <ul>
 *   <li>{@code POST /api/ai/project-task-suggestions/{projectId}/generate} — generate suggested
 *       tasks for a Kanban project via LLM
 *   <li>{@code GET /api/ai/project-task-suggestions/status} — probe whether the AI backend is
 *       available
 * </ul>
 */
@RestController
@RequestMapping("/api/ai/project-task-suggestions")
@RequiredArgsConstructor
@Tag(name = "AI Project Task Suggestions", description = "Generate deliverable task suggestions for a Kanban project using an LLM")
public class ProjectTaskSuggestionController {

  private final ProjectTaskSuggestionService projectTaskSuggestionService;

  /** Optional request body: what the user wants tasks for. */
  public record FocusRequest(@Size(max = 2000) String focus) {}

  /**
   * Generate task suggestions for a Kanban project, grounded in the project's name, description,
   * existing tasks and an optional user focus.
   */
  @PostMapping("/{projectId}/generate")
  @Operation(
      summary = "Generate task suggestions for a Kanban project",
      description =
          "Returns a list of AI-suggested deliverable tasks grounded in the project's name,"
              + " description, existing tasks and an optional free-text focus.")
  @PreAuthorize("@permissionService.hasPermission('AI_FEATURES', 'EXECUTE')")
  public ResponseEntity<TaskSuggestionResponseDTO> generate(@PathVariable Long projectId, @RequestBody(required = false) FocusRequest body) {
    return ResponseEntity.ok(projectTaskSuggestionService.suggestTasks(projectId, body == null ? null : body.focus()));
  }

  /**
   * Probe endpoint — returns whether the AI backend is configured and available.
   *
   * <p>No authentication required so that the frontend can conditionally show the AI trigger
   * button without a separate auth check.
   */
  @GetMapping("/status")
  @Operation(
      summary = "Check AI task suggestion availability",
      description =
          "Returns {\"available\": true} when an LLM provider is configured, false otherwise."
              + " No authentication required.")
  @PreAuthorize("permitAll()")
  public ResponseEntity<Map<String, Boolean>> status() {
    return ResponseEntity.ok(Map.of("available", projectTaskSuggestionService.isAvailable()));
  }
}
