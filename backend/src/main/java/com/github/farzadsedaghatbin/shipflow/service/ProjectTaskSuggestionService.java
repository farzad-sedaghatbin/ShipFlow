package com.github.farzadsedaghatbin.shipflow.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionDTO;
import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionResponseDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.Task;
import com.github.farzadsedaghatbin.shipflow.entity.enums.SuggestionSource;
import com.github.farzadsedaghatbin.shipflow.exception.ResourceNotFoundException;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TaskRepository;
import dev.langchain4j.model.chat.ChatLanguageModel;
import java.util.List;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Service that uses an LLM to suggest tasks for a Kanban project, grounded in the project's
 * name, description and the tasks already on its board — the Kanban equivalent of {@link
 * SprintTaskSuggestionService}.
 *
 * <p>A Kanban project has no sprint goal or pitch to anchor on, so an optional free-text
 * "focus" from the user steers the suggestions. The created tasks are scoped directly to the
 * project (no cycle needed).
 *
 * <p>Pure generation service — no persistence. Task creation from accepted suggestions happens
 * via {@link TaskService#bulkCreate}.
 */
@Service
@Slf4j
public class ProjectTaskSuggestionService {

  /** Cap on existing backlog task titles fed into the prompt, to keep it a reasonable size. */
  private static final int MAX_EXISTING_TASK_TITLES = 15;

  private final ChatLanguageModel chatLanguageModel;
  private final ObjectMapper objectMapper;
  private final ProjectRepository projectRepository;
  private final TaskRepository taskRepository;

  @Autowired
  public ProjectTaskSuggestionService(
      @Autowired(required = false) ChatLanguageModel chatLanguageModel,
      ObjectMapper objectMapper,
      ProjectRepository projectRepository,
      TaskRepository taskRepository) {
    this.chatLanguageModel = chatLanguageModel;
    this.objectMapper = objectMapper;
    this.projectRepository = projectRepository;
    this.taskRepository = taskRepository;
  }

  /** Returns {@code true} when a {@link ChatLanguageModel} bean is configured and available. */
  public boolean isAvailable() {
    return chatLanguageModel != null;
  }

  /**
   * Generate task suggestions for a Kanban project.
   *
   * @param projectId the Kanban project to suggest tasks for
   * @param focus optional free text describing what the user wants tasks for (may be null)
   * @return suggestions; {@code figmaContextUsed} is always {@code false}
   * @throws ResourceNotFoundException if the project doesn't exist
   * @throws IllegalStateException if the LLM is not configured or its response can't be parsed
   */
  public TaskSuggestionResponseDTO suggestTasks(Long projectId, String focus) {
    if (chatLanguageModel == null) {
      throw new IllegalStateException(
          "AI task suggestions are not available: no LLM provider is configured."
              + " Please configure app.ai.provider and the corresponding credentials.");
    }

    Project project = projectRepository.findById(projectId)
        .orElseThrow(() -> new ResourceNotFoundException("Project not found with id: " + projectId));

    List<String> existingTaskTitles = taskRepository.findByProjectIdNotDeleted(projectId).stream()
        .map(Task::getTitle)
        .filter(title -> title != null && !title.isBlank())
        .limit(MAX_EXISTING_TASK_TITLES)
        .collect(Collectors.toList());

    String prompt = buildPrompt(project, focus, existingTaskTitles);

    log.info("Generating AI task suggestions for project '{}' (projectId={})", project.getName(),
        projectId);
    long startTime = System.currentTimeMillis();

    String rawResponse = chatLanguageModel.generate(prompt);

    log.info("AI task suggestions received in {}ms", System.currentTimeMillis() - startTime);

    String json = AIPitchWriterService.stripMarkdownFences(rawResponse);

    List<TaskSuggestionDTO> suggestions;
    try {
      suggestions = objectMapper.readValue(json, new TypeReference<List<TaskSuggestionDTO>>() {});
    } catch (Exception e) {
      log.error("Failed to parse LLM task-suggestion response as JSON. Raw response: {}", rawResponse, e);
      throw new IllegalStateException(
          "AI returned a response that could not be parsed. Please try again.", e);
    }

    // Defensive: drop any suggestion the LLM produced with a missing/empty disciplines list,
    // despite the explicit schema — never surface a broken suggestion. Also force sourceContext
    // to PROJECT regardless of what the LLM returned — never trust it to follow instructions.
    suggestions = suggestions.stream()
        .filter(s -> s.getTitle() != null && !s.getTitle().isBlank())
        .filter(s -> s.getDisciplines() != null && !s.getDisciplines().isEmpty())
        .peek(s -> s.setSourceContext(SuggestionSource.PROJECT))
        .collect(Collectors.toList());

    return TaskSuggestionResponseDTO.builder()
        .suggestions(suggestions)
        .figmaContextUsed(false)
        .build();
  }

  // ── Private helpers ──────────────────────────────────────────────────────────

  private String buildPrompt(Project project, String focus, List<String> existingTaskTitles) {
    StringBuilder sb = new StringBuilder();

    sb.append("You are helping a cross-functional product team plan work on a Kanban board by"
        + " breaking it into concrete, independently shippable tasks.\n\n");
    sb.append("Each task is delivered by the team's disciplines: DESIGN, BACKEND, MOBILE"
        + " (frontend/mobile), and QA. Mark a task with every discipline genuinely needed to call"
        + " it done; use a single discipline only when it truly has no dependency on the"
        + " others.\n\n");

    sb.append("PROJECT CONTEXT:\n");
    sb.append("Project: ").append(project.getName()).append("\n");
    String description = project.getDescription();
    if (description != null && !description.isBlank()) {
      sb.append("Description: ").append(description).append("\n");
    }
    if (focus != null && !focus.isBlank()) {
      sb.append("\nUSER FOCUS (what the user wants tasks for):\n").append(focus.strip())
          .append("\n");
    } else {
      sb.append("\n(No specific focus given — infer sensible next tasks conservatively from the"
          + " project name, description and existing tasks below.)\n");
    }

    if (!existingTaskTitles.isEmpty()) {
      sb.append("\nEXISTING TASKS ALREADY ON THIS BOARD (do not suggest obvious duplicates of"
          + " these):\n");
      for (String title : existingTaskTitles) {
        sb.append("- ").append(title).append("\n");
      }
    }

    sb.append("\nINSTRUCTIONS:\n");
    sb.append("- Suggest 4-8 concrete, actionable tasks.\n");
    sb.append("- Every task MUST be grounded in the PROJECT CONTEXT above — do not invent scope"
        + " unrelated to it.\n");
    sb.append("- Do NOT suggest tasks that duplicate an existing task listed above.\n");
    sb.append("- Use \"sourceContext\": \"PROJECT\" for every task.\n");

    sb.append("\nReturn ONLY a raw JSON array (no markdown fences, no prose) matching EXACTLY this"
        + " schema, one object per task:\n");
    sb.append("[\n");
    sb.append("  {\n");
    sb.append("    \"title\": \"Short, actionable task name (5-10 words)\",\n");
    sb.append("    \"description\": \"2-4 sentences: what to build and how the listed disciplines"
        + " collaborate on it\",\n");
    sb.append("    \"estimateHours\": 12,\n");
    sb.append("    \"sourceContext\": \"PROJECT\",\n");
    sb.append("    \"disciplines\": [\"BACKEND\", \"MOBILE\", \"QA\"]\n");
    sb.append("  }\n");
    sb.append("]\n\n");
    sb.append("Rules:\n");
    sb.append("- \"sourceContext\" must be exactly \"PROJECT\".\n");
    sb.append("- \"disciplines\" must be a non-empty array using only \"DESIGN\", \"BACKEND\","
        + " \"MOBILE\", \"QA\".\n");
    sb.append("- \"estimateHours\" is a rough number (integer or decimal); omit the field (do not"
        + " use null) if truly unknown.\n");
    sb.append("- Return ONLY the raw JSON array, no markdown fences, no explanation");

    return sb.toString();
  }
}
