package io.delivx.authservice.services;

import io.delivx.authservice.dtos.response.UserResponse;
import io.delivx.authservice.exceptions.UserNotFoundException;
import io.delivx.authservice.mappers.UserMapper;
import io.delivx.authservice.repositories.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class UserService {
    private final UserRepository repository;
    private final UserMapper mapper;

    public UserResponse getUserById(UUID id) {
        return mapper.toResponse(
                repository.findById(id).orElseThrow(() ->
                        new UserNotFoundException("User not found with id: " + id)
                )
        );
    }
}
