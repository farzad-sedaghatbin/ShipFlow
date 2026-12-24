package com.github.farzadsedaghatbin.shipflow.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PitchTemplateDTO {
  private Long id;

  @NotBlank
  @Size(max = 255)
  private String name;

  /** Null means the template is available to every project. */
  private Long projectId;

  private String problemStatement;
  private String solution;
  private String rabbitHoles;
  private String risks;
  private String noGos;

  @Min(1)
  @Max(365)
  private Integer appetiteDays;
}
