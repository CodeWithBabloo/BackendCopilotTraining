package com.example.copilottraining.controller;

import com.example.copilottraining.dto.UserRegistrationDto;
import com.example.copilottraining.dto.UserResponseDto;
import com.example.copilottraining.model.User;
import com.example.copilottraining.service.UserRegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/register")
@RequiredArgsConstructor
public class RegistrationController {

    private final UserRegistrationService userRegistrationService;

    @PostMapping
    public ResponseEntity<?> register(@RequestBody UserRegistrationDto dto) {
        try {
            UserResponseDto user = userRegistrationService.register(dto);
            return ResponseEntity.ok().body("User registered successfully. Awaiting approval.");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}
