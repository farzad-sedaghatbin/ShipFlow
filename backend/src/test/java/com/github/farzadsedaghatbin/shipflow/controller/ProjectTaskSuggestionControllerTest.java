package com.github.farzadsedaghatbin.shipflow.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionDTO;
import com.github.farzadsedaghatbin.shipflow.dto.pitch.TaskSuggestionResponseDTO;
import com.github.farzadsedaghatbin.shipflow.entity.enums.Discipline;
import com.github.farzadsedaghatbin.shipflow.entity.enums.SuggestionSource;
import com.github.farzadsedaghatbin.shipflow.service.ProjectTaskSuggestionService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
@ActiveProfiles("test")
@Transactional
class ProjectTaskSuggestionControllerTest {

  @Autowired private MockMvc mockMvc;

  @MockBean private ProjectTaskSuggestionService projectTaskSuggestionService;

  private TaskSuggestionResponseDTO response() {
    return TaskSuggestionResponseDTO.builder()
        .suggestions(List.of(TaskSuggestionDTO.builder()
            .title("Add swimlanes")
            .description("Group cards by assignee.")
            .sourceContext(SuggestionSource.PROJECT)
            .disciplines(List.of(Discipline.BACKEND, Discipline.MOBILE))
            .build()))
        .figmaContextUsed(false)
        .build();
  }

  @Test
  @WithMockUser(roles = "MEMBER")
  void generate_withFocusBody_returnsSuggestions() throws Exception {
    when(projectTaskSuggestionService.suggestTasks(anyLong(), any())).thenReturn(response());

    mockMvc.perform(post("/api/ai/project-task-suggestions/1/generate")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"focus\":\"swimlanes\"}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.suggestions[0].title").value("Add swimlanes"))
        .andExpect(jsonPath("$.suggestions[0].sourceContext").value("PROJECT"));
  }

  @Test
  @WithMockUser(roles = "ADMIN")
  void generate_withoutBody_returnsSuggestions() throws Exception {
    when(projectTaskSuggestionService.suggestTasks(anyLong(), any())).thenReturn(response());

    mockMvc.perform(post("/api/ai/project-task-suggestions/1/generate")).andExpect(status().isOk());
  }

  @Test
  @WithMockUser(roles = "MEMBER")
  void status_reportsAvailability() throws Exception {
    when(projectTaskSuggestionService.isAvailable()).thenReturn(true);

    mockMvc.perform(get("/api/ai/project-task-suggestions/status"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.available").value(true));
  }
}
