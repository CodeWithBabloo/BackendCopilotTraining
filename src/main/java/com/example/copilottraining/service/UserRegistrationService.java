package com.example.copilottraining.service;
import com.example.copilottraining.dto.UserRegistrationDto;
import com.example.copilottraining.dto.UserResponseDto;
import com.example.copilottraining.model.User;
import com.example.copilottraining.model.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserRegistrationService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MessagingService messagingService;

    @Transactional
    public UserResponseDto register(UserRegistrationDto dto) {
        if (userRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already registered");
        }
        User user = User.builder()
                .name(dto.getName())
                .email(dto.getEmail())
                .passwordHash(passwordEncoder.encode(dto.getPassword()))
                .status(User.Status.PENDING)
                .build();
    user = userRepository.save(user);
    // Send user details to queue
    Map<String, Object> userDetails = new HashMap<>();
    userDetails.put("id", user.getId());
    userDetails.put("name", user.getName());
    userDetails.put("email", user.getEmail());
    userDetails.put("status", user.getStatus().name());
    userDetails.put("createdAt", user.getCreatedAt());
    messagingService.sendUserEvent("UserRegistered", userDetails);

    UserResponseDto response = new UserResponseDto();
    response.setId(user.getId());
    response.setName(user.getName());
    response.setEmail(user.getEmail());
    response.setStatus(user.getStatus().name());
    // response.setCreatedAt(user.getCreatedAt());
    return response;
    }
}
