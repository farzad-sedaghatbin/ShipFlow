package com.github.farzadsedaghatbin.shipflow.dto;

import com.github.farzadsedaghatbin.shipflow.entity.enums.ShareResourceType;
import java.time.OffsetDateTime;

/** {@code token} is set only in the response that creates the link: it is not stored. */
public record ShareLinkDTO(Long id, ShareResourceType resourceType, Long resourceId, String token,
    String createdByName, OffsetDateTime createdAt, OffsetDateTime expiresAt, OffsetDateTime lastViewedAt,
    Long viewCount) {
}
