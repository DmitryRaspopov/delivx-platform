package io.delivx.authservice.services;

import io.delivx.authservice.dtos.request.LoginRequest;
import io.delivx.authservice.dtos.request.RegisterRequest;
import io.delivx.authservice.dtos.response.AuthResponse;
import io.delivx.authservice.entities.Role;
import io.delivx.authservice.entities.User;
import io.delivx.authservice.enums.RoleName;
import io.delivx.authservice.exceptions.EmailAlreadyExistsException;
import io.delivx.authservice.exceptions.InvalidCredentialsException;
import io.delivx.authservice.mappers.UserMapper;
import io.delivx.authservice.repositories.RoleRepository;
import io.delivx.authservice.repositories.UserRepository;
import io.delivx.authservice.security.JwtProperties;
import io.delivx.authservice.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private JwtProperties jwtProperties;

    @Mock
    private UserMapper userMapper;

    @InjectMocks
    private AuthService authService;

    @BeforeEach
    void setUp() {
        clearInvocations(passwordEncoder);
    }

    @Test
    void shouldRegisterUserWithDefaultUserRole() {
        RegisterRequest request = new RegisterRequest("dmitry@delivx.io", "testPassword");
        Role userRole = new Role();
        userRole.setName(RoleName.USER);

        User mappedUser = new User();
        mappedUser.setEmail("dmitry@delivx.io");

        UUID savedUserId = UUID.randomUUID();

        when(userRepository.existsByEmailIgnoreCase("dmitry@delivx.io")).thenReturn(false);
        when(roleRepository.findByName(RoleName.USER)).thenReturn(Optional.of(userRole));
        when(userMapper.toEntity(request)).thenReturn(mappedUser);
        when(passwordEncoder.encode("testPassword")).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(savedUserId);
            return user;
        });
        when(jwtService.generateAccessToken(eq(savedUserId), eq("dmitry@delivx.io"), anyCollection()))
                .thenReturn("jwt-access-token");

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(userCaptor.capture());

        User savedUser = userCaptor.getValue();
        assertThat(savedUser.getPassword()).isEqualTo("encoded-password");
        assertThat(savedUser.getRoles()).extracting(Role::getName).containsExactly(RoleName.USER);
        assertThat(response.accessToken()).isEqualTo("jwt-access-token");
    }

    @Test
    void shouldThrowExceptionWhenEmailAlreadyExists() {
        RegisterRequest request = new RegisterRequest("dmitry@delivx.io", "testPassword");
        when(userRepository.existsByEmailIgnoreCase("dmitry@delivx.io")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(request))
                .isInstanceOf(EmailAlreadyExistsException.class);

        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).saveAndFlush(any());
    }

    @Test
    void shouldLoginSuccessfullyWithValidCredentials() {
        LoginRequest request = new LoginRequest("dmitry@delivx.io", "testPassword");
        Role userRole = new Role();
        userRole.setName(RoleName.USER);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("dmitry@delivx.io");
        user.setPassword("encoded-password");
        user.setRoles(Set.of(userRole));

        when(userRepository.findByEmailIgnoreCase("dmitry@delivx.io")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("testPassword", "encoded-password")).thenReturn(true);
        when(jwtService.generateAccessToken(eq(user.getId()), eq("dmitry@delivx.io"), anyCollection()))
                .thenReturn("jwt-access-token");

        AuthResponse response = authService.login(request);

        assertThat(response.accessToken()).isEqualTo("jwt-access-token");
    }

    @Test
    void shouldThrowExceptionWhenPasswordIsInvalid() {
        LoginRequest request = new LoginRequest("dmitry@delivx.io", "invalidTestPassword");
        User user = new User();
        user.setEmail("dmitry@delivx.io");
        user.setPassword("encoded-password");

        when(userRepository.findByEmailIgnoreCase("dmitry@delivx.io")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("invalidTestPassword", "encoded-password")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(jwtService, never()).generateAccessToken(any(), anyString(), anyCollection());
    }

    @Test
    void shouldCallPasswordEncoderEvenWhenUserNotFound() {
        LoginRequest request = new LoginRequest("pizzanotfound@delivx.io", "testPassword");
        when(userRepository.findByEmailIgnoreCase("pizzanotfound@delivx.io")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(request))
                .isInstanceOf(InvalidCredentialsException.class);

        verify(passwordEncoder).matches(eq("testPassword"), nullable(String.class));
        verify(jwtService, never()).generateAccessToken(any(), anyString(), anyCollection());
    }

    @Test
    void shouldNormalizeEmailOnRegistration() {
        RegisterRequest request = new RegisterRequest("  DMITRY@DelivX.io  ", "testPassword");
        Role userRole = new Role();
        userRole.setName(RoleName.USER);

        User mappedUser = new User();
        UUID savedUserId = UUID.randomUUID();

        when(userRepository.existsByEmailIgnoreCase("dmitry@delivx.io")).thenReturn(false);
        when(roleRepository.findByName(RoleName.USER)).thenReturn(Optional.of(userRole));
        when(userMapper.toEntity(request)).thenReturn(mappedUser);
        when(passwordEncoder.encode("testPassword")).thenReturn("encoded-password");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> {
            User user = invocation.getArgument(0);
            user.setId(savedUserId);
            return user;
        });
        when(jwtService.generateAccessToken(eq(savedUserId), eq("dmitry@delivx.io"), anyCollection()))
                .thenReturn("jwt-access-token");

        AuthResponse response = authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).existsByEmailIgnoreCase("dmitry@delivx.io");
        verify(userRepository).saveAndFlush(userCaptor.capture());

        assertThat(userCaptor.getValue().getEmail()).isEqualTo("dmitry@delivx.io");
        assertThat(response.accessToken()).isEqualTo("jwt-access-token");
    }

    @Test
    void shouldNormalizeEmailOnLogin() {
        LoginRequest request = new LoginRequest("  DMITRY@DelivX.io  ", "testPassword");
        Role userRole = new Role();
        userRole.setName(RoleName.USER);

        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail("dmitry@delivx.io");
        user.setPassword("encoded-password");
        user.setRoles(Set.of(userRole));

        when(userRepository.findByEmailIgnoreCase("dmitry@delivx.io")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("testPassword", "encoded-password")).thenReturn(true);
        when(jwtService.generateAccessToken(eq(user.getId()), eq("dmitry@delivx.io"), anyCollection()))
                .thenReturn("jwt-access-token");

        AuthResponse response = authService.login(request);

        verify(userRepository).findByEmailIgnoreCase("dmitry@delivx.io");
        assertThat(response.accessToken()).isEqualTo("jwt-access-token");
    }
}
