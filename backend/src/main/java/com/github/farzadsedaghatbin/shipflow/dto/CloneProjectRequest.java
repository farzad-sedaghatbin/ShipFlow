package com.github.farzadsedaghatbin.shipflow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** What to copy when cloning a project (or starting one from a template). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CloneProjectRequest {
  @NotBlank
  @Size(max = 255)
  private String name;

  @NotBlank
  @Size(max = 10)
  private String projectKey;

  private String description;

  @Builder.Default
  private boolean includeEpics = true;
  @Builder.Default
  private boolean includePitches = true;
  @Builder.Default
  private boolean includeTasks = true;
  @Builder.Default
  private boolean includeCustomFields = true;
}
