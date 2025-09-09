package com.example.copilottraining.controller;
import com.example.copilottraining.dto.LoginRequestDto;
import com.example.copilottraining.model.User;
import com.example.copilottraining.model.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${jwt.secret}")
    private String jwtSecret;
    @Value("${jwt.expiration-ms:3600000}")
    private long jwtExpirationMs;
    @Value("${jwt.issuer:copilot-training}")
    private String jwtIssuer;
    @Value("${app.admin.emails}")
    private String adminEmails;

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequestDto dto) {
        Optional<User> userOpt = userRepository.findByEmail(dto.getEmail());
        if (userOpt.isEmpty() || !passwordEncoder.matches(dto.getPassword(), userOpt.get().getPasswordHash())) {
            return ResponseEntity.status(401).body("Invalid credentials");
        }
        User user = userOpt.get();
        List<String> roles = new ArrayList<>();
        if (Arrays.asList(adminEmails.split(",")).stream().map(String::trim).anyMatch(e -> e.equalsIgnoreCase(user.getEmail()))) {
            roles.add("ROLE_ADMIN");
        } else {
            roles.add("ROLE_USER");
        }
        String token = Jwts.builder()
                .setSubject(user.getId().toString())
                .claim("email", user.getEmail())
                .claim("roles", roles)
                .setIssuer(jwtIssuer)
                .setIssuedAt(Date.from(Instant.now()))
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpirationMs))
                .signWith(SignatureAlgorithm.HS256, jwtSecret.getBytes())
                .compact();
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("roles", roles);
        return ResponseEntity.ok(response);
    }
    @GetMapping("/users/exists")
    public Map<String, Boolean> userExists(@RequestParam String email) {
        boolean exists = userRepository.findByEmail(email).isPresent();
        return Collections.singletonMap("exists", exists);
    }
    // --- Admin Endpoints ---
    @GetMapping("/admin/pending")
    public List<User> getPendingUsers() {
        return userRepository.findAll().stream()
                .filter(u -> u.getStatus() == User.Status.PENDING)
                .toList();
    }

    @PostMapping("/admin/approve/{id}")
    public ResponseEntity<?> approveUser(@PathVariable UUID id) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        User user = userOpt.get();
        user.setStatus(User.Status.APPROVED);
        userRepository.save(user);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/admin/reject/{id}")
    public ResponseEntity<?> rejectUser(@PathVariable UUID id) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        User user = userOpt.get();
        user.setStatus(User.Status.REJECTED);
        userRepository.save(user);
        return ResponseEntity.ok().build();
    }
}
