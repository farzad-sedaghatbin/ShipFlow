package com.github.farzadsedaghatbin.shipflow.entity;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.*;

/** A starting point for a new pitch. {@code project == null} means every project can use it. */
@Entity
@Table(name = "pitch_templates")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PitchTemplate {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String name;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "project_id")
  private Project project;

  @Column(columnDefinition = "TEXT")
  private String problemStatement;

  @Column(columnDefinition = "TEXT")
  private String solution;

  @Column(columnDefinition = "TEXT")
  private String rabbitHoles;

  @Column(columnDefinition = "TEXT")
  private String risks;

  @Column(columnDefinition = "TEXT")
  private String noGos;

  private Integer appetiteDays;

  @Column(nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  private OffsetDateTime deletedAt;

  @PrePersist
  protected void onCreate() {
    createdAt = OffsetDateTime.now();
  }
}
