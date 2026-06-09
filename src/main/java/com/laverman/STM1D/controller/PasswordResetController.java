package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.PasswordResetToken;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.PasswordResetRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.EmailService;
import com.laverman.STM1D.service.PasswordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/password")
public class PasswordResetController {

    private final UserRepository userRepository;
    private final PasswordResetRepository tokenRepository;
    private final EmailService emailService;
    private final PasswordService passwordService;

    public PasswordResetController(UserRepository userRepository,
                                   PasswordResetRepository tokenRepository,
                                   EmailService emailService,
                                   PasswordService passwordService) {
        this.userRepository  = userRepository;
        this.tokenRepository = tokenRepository;
        this.emailService    = emailService;
        this.passwordService = passwordService;
    }

    // Stap 1: reset aanvragen
    @PostMapping("/forgot")
    public ResponseEntity<?> forgotPassword(@RequestBody Map<String, String> body) {
        String email = body.get("email");
        log.info("Wachtwoord reset aangevraagd voor email: {}", email);

        Optional<User> optionalUser = userRepository.findByEmail(email);

        // Altijd zelfde response zodat je niet kunt raden welke emails bestaan
        if (optionalUser.isEmpty()) {
            log.info("Wachtwoord reset aangevraagd voor onbekend email: {}", email);
            return ResponseEntity.ok("Als dit email bekend is, ontvang je een reset link.");
        }

        User user = optionalUser.get();

        // Genereer unieke token
        String token = UUID.randomUUID().toString();

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setToken(token);
        resetToken.setExpiresAt(LocalDateTime.now().plusHours(1));
        resetToken.setUsed(false);

        tokenRepository.save(resetToken);

        // Stuur email
        String resetLink = "https://ar-8.nl/reset-password?token=" + token;
        emailService.sendPasswordResetEmail(email, resetLink);
        log.info("Reset link verstuurd naar: {}", email);

        return ResponseEntity.ok("Als dit email bekend is, ontvang je een reset link.");
    }

    // Stap 2: token valideren
    @GetMapping("/validate")
    public ResponseEntity<?> validateToken(@RequestParam String token) {
        Optional<PasswordResetToken> optionalToken = tokenRepository.findByToken(token);

        if (optionalToken.isEmpty()) {
            log.info("Token validatie mislukt: token niet gevonden");
            return ResponseEntity.status(400).body("Ongeldige link");
        }

        PasswordResetToken resetToken = optionalToken.get();

        if (resetToken.isUsed()) {
            log.info("Token validatie mislukt: token al gebruikt voor {}", resetToken.getUser().getEmail());
            return ResponseEntity.status(400).body("Deze link is al gebruikt");
        }

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            log.info("Token validatie mislukt: token verlopen voor {}", resetToken.getUser().getEmail());
            return ResponseEntity.status(400).body("Deze link is verlopen");
        }

        return ResponseEntity.ok("Geldig");
    }

    // Stap 3: nieuw wachtwoord instellen
    @PostMapping("/reset")
    public ResponseEntity<?> resetPassword(@RequestBody Map<String, String> body) {
        String token    = body.get("token");
        String password = body.get("password");
        String confirm  = body.get("confirm");

        if (!password.equals(confirm)) {
            log.info("Wachtwoord reset mislukt: wachtwoorden komen niet overeen");
            return ResponseEntity.status(400).body("Wachtwoorden komen niet overeen");
        }

        if (password.length() < 6) {
            log.info("Wachtwoord reset mislukt: wachtwoord te kort");
            return ResponseEntity.status(400).body("Wachtwoord moet minimaal 6 tekens zijn");
        }

        Optional<PasswordResetToken> optionalToken = tokenRepository.findByToken(token);

        if (optionalToken.isEmpty()) {
            log.info("Wachtwoord reset mislukt: token niet gevonden");
            return ResponseEntity.status(400).body("Ongeldige link");
        }

        PasswordResetToken resetToken = optionalToken.get();

        if (resetToken.isUsed()) {
            log.info("Wachtwoord reset mislukt: token al gebruikt voor {}", resetToken.getUser().getEmail());
            return ResponseEntity.status(400).body("Deze link is al gebruikt");
        }

        if (resetToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            log.info("Wachtwoord reset mislukt: token verlopen voor {}", resetToken.getUser().getEmail());
            return ResponseEntity.status(400).body("Deze link is verlopen");
        }

        // Wachtwoord updaten
        User user = resetToken.getUser();
        user.setPassword(passwordService.hashPassword(password));
        userRepository.save(user);

        // Token markeren als gebruikt
        resetToken.setUsed(true);
        tokenRepository.save(resetToken);
        log.info("Wachtwoord succesvol gewijzigd voor: {}", user.getEmail());

        return ResponseEntity.ok("Wachtwoord gewijzigd");
    }
}