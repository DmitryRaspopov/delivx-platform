package io.delivx.authservice.dtos.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;

@Builder
public record RegisterRequest(
        @Email(message = "{validation.email.email}")
        @NotBlank(message = "{validation.email.notBlank}")
        @Size(max = 255, message = "{validation.email.size}")
        String email,

        @NotBlank(message = "{validation.password.notBlank}")
        @Size(min = 8, max = 72, message = "{validation.password.registerSize}")
        String password
) {
}
