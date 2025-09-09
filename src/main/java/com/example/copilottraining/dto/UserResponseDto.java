package com.example.copilottraining.dto;

import lombok.Data;
import java.time.Instant;
import java.util.UUID;

@Data
public class UserResponseDto {
    private UUID id;
    private String name;
    private String email;
    private String status;
    private Instant createdAt;
}
