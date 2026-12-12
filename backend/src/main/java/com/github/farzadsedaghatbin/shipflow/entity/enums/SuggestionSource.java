package com.github.farzadsedaghatbin.shipflow.entity.enums;

/**
 * Which context an AI-suggested task was grounded in.
 *
 * <p>Not persisted — used only on AI task-suggestion DTOs.
 */
public enum SuggestionSource {
  /** Grounded only in the pitch's text fields (problem, solution, appetite, etc). */
  PITCH,

  /** Also grounded in Figma design context fetched from the pitch's wireframe links. */
  PITCH_DESIGN,

  /** Grounded in a Scrum sprint's goal and existing backlog, not a pitch. */
  SPRINT,

  /** Grounded in a Kanban project's name, description and existing tasks, not a pitch/sprint. */
  PROJECT
}
