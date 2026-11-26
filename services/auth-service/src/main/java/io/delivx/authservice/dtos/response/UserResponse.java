package io.delivx.authservice.dtos.response;

import io.delivx.authservice.enums.RoleName;
import lombok.Builder;

import java.util.Set;
import java.util.UUID;

@Builder
public record UserResponse(
        UUID id,
        String email,
        Set<RoleName> roles
) {
}
