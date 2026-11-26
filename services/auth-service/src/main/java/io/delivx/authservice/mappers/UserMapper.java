package io.delivx.authservice.mappers;

import io.delivx.authservice.dtos.request.RegisterRequest;
import io.delivx.authservice.dtos.response.UserResponse;
import io.delivx.authservice.entities.Role;
import io.delivx.authservice.entities.User;
import io.delivx.authservice.enums.RoleName;
import org.mapstruct.*;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING,
        unmappedTargetPolicy = ReportingPolicy.ERROR)
public interface UserMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "password", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "roles", ignore = true)
    User toEntity(RegisterRequest request);

    UserResponse toResponse(User user);

    default RoleName mapRoleToRoleName(Role role) {
        return role != null ? role.getName() : null;
    }
}
