package com.github.farzadsedaghatbin.shipflow.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Everything an outsider may see, for public share links and guest accounts. It is deliberately a
 * separate, narrow projection: no people, e-mail addresses, comments, attachments, work logs or
 * task descriptions. Add a field here only if it is safe for anyone on the internet to read.
 */
public record SharedViewDTO(String type, String projectName, Pitch pitch, List<Scope> hillChart, List<Epic> roadmap) {

  public record Pitch(Long id, String title, String status, Integer appetiteDays, String description,
      String problemStatement, String solution, String rabbitHoles, String risks, String noGos) {
  }

  public record Scope(String name, int position) {
  }

  public record Epic(String name, String status, String color, LocalDate startDate, LocalDate endDate,
      List<RoadmapItem> pitches) {
  }

  public record RoadmapItem(String title, String status) {
  }
}
