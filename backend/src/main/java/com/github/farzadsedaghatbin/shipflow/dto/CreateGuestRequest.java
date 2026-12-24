package com.github.farzadsedaghatbin.shipflow.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateGuestRequest(@NotBlank @Size(max = 100) String username, @Email @Size(max = 255) String email,
    @NotBlank @Size(min = 8, max = 100) String password) {
}
