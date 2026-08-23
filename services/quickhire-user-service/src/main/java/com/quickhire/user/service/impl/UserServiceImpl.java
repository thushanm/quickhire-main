package com.quickhire.user.service.impl;

import com.quickhire.user.dto.UserRequestDTO;
import com.quickhire.user.dto.UserResponseDTO;
import com.quickhire.user.entity.User;
import com.quickhire.user.repository.UserRepository;
import com.quickhire.user.service.UserService;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    // Manual constructor
    public UserServiceImpl(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public UserResponseDTO registerUser(UserRequestDTO dto) {

        User user = new User();

        user.setEmail(dto.getEmail());
        user.setPassword(dto.getPassword());
        user.setFullName(dto.getFullName());

        if (dto.getRole() != null && !dto.getRole().isBlank()) {
            user.setRole(User.Role.valueOf(dto.getRole().toUpperCase()));
        }

        user.setResumeUrl(dto.getResumeUrl());
        user.setLogoUrl(dto.getLogoUrl());

        User saved = userRepository.save(user);

        return mapToDTO(saved);
    }

    @Override
    public void deleteUser(Long id) {

        userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found with id: " + id)
                );

        userRepository.deleteById(id);
    }

    @Override
    public UserResponseDTO getUserById(Long id) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found with id: " + id)
                );

        return mapToDTO(user);
    }

    @Override
    public UserResponseDTO updateUser(
            Long id,
            UserRequestDTO dto) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found with id: " + id)
                );

        if (dto.getEmail() != null) {
            user.setEmail(dto.getEmail());
        }

        if (dto.getPassword() != null) {
            user.setPassword(dto.getPassword());
        }

        if (dto.getFullName() != null) {
            user.setFullName(dto.getFullName());
        }

        if (dto.getRole() != null && !dto.getRole().isBlank()) {
            user.setRole(
                    User.Role.valueOf(dto.getRole().toUpperCase())
            );
        }

        if (dto.getResumeUrl() != null) {
            user.setResumeUrl(dto.getResumeUrl());
        }

        if (dto.getLogoUrl() != null) {
            user.setLogoUrl(dto.getLogoUrl());
        }

        return mapToDTO(userRepository.save(user));
    }

    @Override
    public List<UserResponseDTO> getAllUsers() {

        return userRepository.findAll()
                .stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private UserResponseDTO mapToDTO(User user) {

        UserResponseDTO dto = new UserResponseDTO();

        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());

        if (user.getRole() != null) {
            dto.setRole(user.getRole().name());
        }

        dto.setResumeUrl(user.getResumeUrl());
        dto.setLogoUrl(user.getLogoUrl());

        return dto;
    }
}