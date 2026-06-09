package com.laverman.STM1D.controller;

import com.laverman.STM1D.dto.LoginResponse;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import com.laverman.STM1D.service.PasswordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Slf4j
@RestController
@RequestMapping("/auth")
public class LoginController {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final JwtService jwtService;

    public LoginController(UserRepository userRepository,
                           PasswordService passwordService,
                           JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody User loginRequest) {
        log.info("Inlogpoging voor email: {}", loginRequest.getEmail());
        Optional<User> optionalUser = userRepository.findByEmail(loginRequest.getEmail());

        if (optionalUser.isEmpty()) {
            log.info("Inlogpoging mislukt: email niet gevonden - {}", loginRequest.getEmail());
            return ResponseEntity.status(401).body("Ongeldige email of wachtwoord");
        }

        User user = optionalUser.get();

        boolean passwordCorrect = passwordService.verifyPassword(
                loginRequest.getPassword(),
                user.getPassword()
        );

        if (!passwordCorrect) {
            log.info("Inlogpoging mislukt: ongeldig wachtwoord voor {}", loginRequest.getEmail());
            return ResponseEntity.status(401).body("Ongeldige email of wachtwoord");
        }

        String token = jwtService.generateToken(user.getEmail());
        log.info("Gebruiker ingelogd: {}", user.getEmail());
        return ResponseEntity.ok(new LoginResponse(token));
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMe(@RequestHeader("Authorization") String authHeader) {
        try {
            String token = authHeader.substring(7);
            String email = jwtService.extractEmail(token);
            Optional<User> optionalUser = userRepository.findByEmail(email);

            if (optionalUser.isEmpty()) {
                log.info("Token geldig maar gebruiker niet gevonden: {}", email);
                return ResponseEntity.status(401).body("Gebruiker niet gevonden");
            }

            User user = optionalUser.get();
            Map<String, String> response = new HashMap<>();
            response.put("name", user.getName());
            response.put("email", user.getEmail());
            response.put("role", user.getRole().name());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.info("Ongeldige token bij /auth/me: {}", e.getMessage());
            return ResponseEntity.status(400).body("Ongeldige token");
        }
    }
}
