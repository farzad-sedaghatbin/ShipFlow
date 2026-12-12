package com.github.farzadsedaghatbin.shipflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionResponseDTO;
import com.github.farzadsedaghatbin.shipflow.entity.Project;
import com.github.farzadsedaghatbin.shipflow.entity.Task;
import com.github.farzadsedaghatbin.shipflow.entity.enums.SuggestionSource;
import com.github.farzadsedaghatbin.shipflow.exception.ResourceNotFoundException;
import com.github.farzadsedaghatbin.shipflow.repository.ProjectRepository;
import com.github.farzadsedaghatbin.shipflow.repository.TaskRepository;
import dev.langchain4j.model.chat.ChatLanguageModel;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests for {@link ProjectTaskSuggestionService} (Kanban AI task generation). */
@ExtendWith(MockitoExtension.class)
class ProjectTaskSuggestionServiceTest {

  @Mock private ChatLanguageModel chatLanguageModel;
  @Mock private ProjectRepository projectRepository;
  @Mock private TaskRepository taskRepository;

  private ProjectTaskSuggestionService service;

  private static final String VALID_JSON =
      """
      [
        {"title": "Build board filters", "description": "Filter cards by assignee.",
         "estimateHours": 6, "sourceContext": "SPRINT", "disciplines": ["BACKEND", "MOBILE"]},
        {"title": "No disciplines", "description": "dropped", "disciplines": []},
        {"title": "", "description": "blank title dropped", "disciplines": ["QA"]}
      ]
      """;

  @BeforeEach
  void setUp() {
    service =
        new ProjectTaskSuggestionService(
            chatLanguageModel, new ObjectMapper(), projectRepository, taskRepository);
  }

  private Project project() {
    return Project.builder().id(5L).name("Support Desk").description("Customer tickets").build();
  }

  @Test
  void isAvailable_reflectsModelPresence() {
    assertThat(service.isAvailable()).isTrue();
    assertThat(
            new ProjectTaskSuggestionService(null, new ObjectMapper(), projectRepository, taskRepository)
                .isAvailable())
        .isFalse();
  }

  @Test
  void suggestTasks_parsesFiltersAndForcesProjectSource() {
    when(projectRepository.findById(5L)).thenReturn(Optional.of(project()));
    when(taskRepository.findByProjectIdNotDeleted(5L))
        .thenReturn(List.of(Task.builder().title("Existing card").build()));
    when(chatLanguageModel.generate(org.mockito.ArgumentMatchers.anyString())).thenReturn(VALID_JSON);

    TaskSuggestionResponseDTO result = service.suggestTasks(5L, "Improve the board");

    assertThat(result.getSuggestions()).hasSize(1);
    assertThat(result.getSuggestions().get(0).getTitle()).isEqualTo("Build board filters");
    assertThat(result.getSuggestions().get(0).getSourceContext()).isEqualTo(SuggestionSource.PROJECT);
    assertThat(result.isFigmaContextUsed()).isFalse();

    ArgumentCaptor<String> prompt = ArgumentCaptor.forClass(String.class);
    verify(chatLanguageModel).generate(prompt.capture());
    assertThat(prompt.getValue())
        .contains("Support Desk")
        .contains("Customer tickets")
        .contains("Improve the board")
        .contains("Existing card");
  }

  @Test
  void suggestTasks_withoutFocus_stillBuildsPrompt() {
    when(projectRepository.findById(5L)).thenReturn(Optional.of(project()));
    when(taskRepository.findByProjectIdNotDeleted(5L)).thenReturn(List.of());
    when(chatLanguageModel.generate(org.mockito.ArgumentMatchers.anyString())).thenReturn("[]");

    assertThat(service.suggestTasks(5L, null).getSuggestions()).isEmpty();
  }

  @Test
  void suggestTasks_unknownProject_throwsNotFound() {
    when(projectRepository.findById(9L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.suggestTasks(9L, null))
        .isInstanceOf(ResourceNotFoundException.class);
  }

  @Test
  void suggestTasks_noModel_throwsIllegalState() {
    ProjectTaskSuggestionService noModel =
        new ProjectTaskSuggestionService(null, new ObjectMapper(), projectRepository, taskRepository);
    assertThatThrownBy(() -> noModel.suggestTasks(5L, null)).isInstanceOf(IllegalStateException.class);
  }

  @Test
  void suggestTasks_unparseableResponse_throwsIllegalState() {
    when(projectRepository.findById(5L)).thenReturn(Optional.of(project()));
    when(taskRepository.findByProjectIdNotDeleted(5L)).thenReturn(List.of());
    when(chatLanguageModel.generate(org.mockito.ArgumentMatchers.anyString())).thenReturn("not json");
    assertThatThrownBy(() -> service.suggestTasks(5L, null)).isInstanceOf(IllegalStateException.class);
  }
}
