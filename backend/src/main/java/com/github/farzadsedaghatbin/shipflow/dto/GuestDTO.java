package com.github.farzadsedaghatbin.shipflow.dto;

import java.time.LocalDateTime;

public record GuestDTO(Long id, String username, String email, LocalDateTime createdAt) {
}
