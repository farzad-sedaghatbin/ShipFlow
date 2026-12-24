package com.github.farzadsedaghatbin.shipflow.dto;

import com.github.farzadsedaghatbin.shipflow.entity.enums.ShareResourceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** {@code expiresInDays} null means the link works until it is revoked. */
public record CreateShareLinkRequest(@NotNull ShareResourceType resourceType, @NotNull Long resourceId,
    @Min(1) @Max(365) Integer expiresInDays) {
}
