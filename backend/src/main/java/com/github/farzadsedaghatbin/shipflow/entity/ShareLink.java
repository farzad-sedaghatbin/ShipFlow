package com.github.farzadsedaghatbin.shipflow.entity;

import com.github.farzadsedaghatbin.shipflow.entity.enums.ShareResourceType;
import jakarta.persistence.*;
import java.time.OffsetDateTime;
import lombok.*;

/** A public, read-only link to one pitch, hill chart or roadmap. Only the token's hash is stored. */
@Entity
@Table(name = "share_links")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShareLink {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 64)
  private String tokenHash;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ShareResourceType resourceType;

  /** Pitch id, or project id for a roadmap. */
  @Column(nullable = false)
  private Long resourceId;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "created_by_id")
  private User createdBy;

  @Column(nullable = false, updatable = false)
  private OffsetDateTime createdAt;

  private OffsetDateTime expiresAt;
  private OffsetDateTime revokedAt;
  private OffsetDateTime lastViewedAt;

  @Column(nullable = false)
  @Builder.Default
  private Long viewCount = 0L;

  @PrePersist
  protected void onCreate() {
    createdAt = OffsetDateTime.now();
  }
}
