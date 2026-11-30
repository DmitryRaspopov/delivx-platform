package io.delivx.authservice.services;

import io.delivx.authservice.dtos.request.LoginRequest;
import io.delivx.authservice.dtos.request.RegisterRequest;
import io.delivx.authservice.dtos.response.AuthResponse;
import io.delivx.authservice.entities.Role;
import io.delivx.authservice.entities.User;
import io.delivx.authservice.enums.RoleName;
import io.delivx.authservice.exceptions.EmailAlreadyExistsException;
import io.delivx.authservice.exceptions.InvalidCredentialsException;
import io.delivx.authservice.exceptions.RoleNotFoundException;
import io.delivx.authservice.mappers.UserMapper;
import io.delivx.authservice.repositories.RoleRepository;
import io.delivx.authservice.repositories.UserRepository;
import io.delivx.authservice.security.JwtProperties;
import io.delivx.authservice.security.JwtService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;
    private final String dummyPasswordHash;

    public AuthService(UserRepository userRepository, RoleRepository roleRepository, UserMapper userMapper, PasswordEncoder passwordEncoder, JwtService jwtService, JwtProperties jwtProperties) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
        this.dummyPasswordHash = passwordEncoder.encode("dummy-password-for-timing-protection");
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new EmailAlreadyExistsException();
        }

        Role defaultRole = roleRepository.findByName(RoleName.USER)
                .orElseThrow(() -> new RoleNotFoundException("Default role USER not found"));

        User userToSave = userMapper.toEntity(request);
        userToSave.setPassword(passwordEncoder.encode(request.password()));
        userToSave.setEmail(normalizedEmail);
        userToSave.getRoles().add(defaultRole);
        User savedUser;
        try {
            savedUser = userRepository.saveAndFlush(userToSave);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException();
        }

        return buildAuthResponse(savedUser);
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = normalizeEmail(request.email());
        Optional<User> userOptional = userRepository.findByEmailIgnoreCase(normalizedEmail);

        String hashToVerify = userOptional
                .map(User::getPassword)
                .orElse(dummyPasswordHash);

        boolean passwordMatches = passwordEncoder.matches(request.password(), hashToVerify);
        if (userOptional.isEmpty() || !passwordMatches) {
            throw new InvalidCredentialsException();
        }

        return buildAuthResponse(userOptional.get());
    }

    private AuthResponse buildAuthResponse(User user) {
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .toList();

        String jwt = jwtService.generateAccessToken(
                user.getId(),
                user.getEmail(),
                roles
        );

        return AuthResponse.of(
                jwt,
                jwtProperties.expirationMs(),
                userMapper.toResponse(user)
        );
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
