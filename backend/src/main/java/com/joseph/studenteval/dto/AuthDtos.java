package com.joseph.studenteval.dto;

import com.joseph.studenteval.dto.OrgDtos.UserView;
import jakarta.validation.constraints.NotBlank;

/**
 * Request/response payloads of the authentication endpoint.
 */
public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank String username,
            @NotBlank String password) {
    }

    public record LoginResponse(String token, UserView user) {
    }

    public record ChangePasswordRequest(
            @NotBlank String oldPassword,
            @NotBlank String newPassword) {
    }
}
