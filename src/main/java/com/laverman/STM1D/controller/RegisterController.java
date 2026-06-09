package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.Role;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.EmailService;
import com.laverman.STM1D.service.PasswordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/auth")
public class RegisterController {

    private final UserRepository userRepository;
    private final PasswordService passwordService;
    private final EmailService emailService;

    public RegisterController(UserRepository userRepository,
                              PasswordService passwordService,
                              EmailService emailService) {
        this.userRepository  = userRepository;
        this.passwordService = passwordService;
        this.emailService    = emailService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody User user) {
        log.info("Registratiepoging voor email: {}", user.getEmail());

        if (userRepository.findByEmail(user.getEmail()).isPresent()) {
            log.info("Registratie mislukt: email al in gebruik - {}", user.getEmail());
            return ResponseEntity.badRequest().body("Email is al in gebruik");
        }

        if (user.getPassword().length() < 6) {
            log.info("Registratie mislukt: wachtwoord te kort voor {}", user.getEmail());
            return ResponseEntity.badRequest().body("Wachtwoord moet minimaal 6 tekens zijn");
        }

        user.setRole(Role.USER);
        user.setPassword(passwordService.hashPassword(user.getPassword()));

        User savedUser = userRepository.save(user);
        log.info("Nieuwe gebruiker geregistreerd: {}", savedUser.getEmail());

        // Email asynchroon op achtergrond versturen
        new Thread(() -> {
            try {
                emailService.sendWelcomeEmail(savedUser.getEmail(), savedUser.getName());
            } catch (Exception e) {
                log.info("Welkomstmail mislukt voor {}: {}", savedUser.getEmail(), e.getMessage());
            }
        }).start();

        savedUser.setPassword(null);
        return ResponseEntity.ok(savedUser);
    }
}