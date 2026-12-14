package com.github.farzadsedaghatbin.shipflow.dto;

import java.util.List;

/** The landing page of the guest portal. */
public record GuestProjectDTO(String projectName, List<Item> pitches) {

  public record Item(Long id, String title, String status) {
  }
}
