package io.delivx.authservice.services;

import io.delivx.authservice.dtos.response.UserResponse;
import io.delivx.authservice.entities.User;
import io.delivx.authservice.exceptions.UserNotFoundException;
import io.delivx.authservice.mappers.UserMapper;
import io.delivx.authservice.repositories.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository repository;

    @Mock
    private UserMapper mapper;

    @InjectMocks
    private UserService userService;

    @Test
    void shouldReturnUserResponseWhenUserExists() {
        UUID userId = UUID.randomUUID();
        User user = new User();
        user.setId(userId);
        user.setEmail("dmitry@delivx.io");

        UserResponse expectedResponse = mock(UserResponse.class);

        when(repository.findById(userId)).thenReturn(Optional.of(user));
        when(mapper.toResponse(user)).thenReturn(expectedResponse);

        UserResponse actualResponse = userService.getUserById(userId);

        assertThat(actualResponse).isSameAs(expectedResponse);
        verify(repository).findById(userId);
        verify(mapper).toResponse(user);
    }

    @Test
    void shouldThrowUserNotFoundExceptionWhenUserDoesNotExist() {
        UUID missingUserId = UUID.randomUUID();
        when(repository.findById(missingUserId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(missingUserId))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessage("User not found with id: " + missingUserId);

        verify(mapper, never()).toResponse(any());
    }
}
