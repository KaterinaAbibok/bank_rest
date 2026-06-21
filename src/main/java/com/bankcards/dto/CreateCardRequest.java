package com.bankcards.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record CreateCardRequest(
        @NotNull(message = "User ID is required")
        Long userId,

        @NotBlank(message = "Owner name is required")
        @Size(min = 2, max = 100, message = "Owner name must be between 2 and 100 characters")
        String ownerName,

        @NotNull(message = "Expiration date is required")
        @Future(message = "Expiration date must be in the future")
        LocalDate expirationDate
) {
}
