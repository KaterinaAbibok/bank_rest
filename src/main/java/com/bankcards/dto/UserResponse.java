package com.bankcards.dto;

import com.bankcards.entity.Role;

public record UserResponse(Long id, String username, Role role) {
}
