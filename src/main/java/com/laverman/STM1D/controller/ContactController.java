package com.laverman.STM1D.controller;

import com.laverman.STM1D.service.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/contact")
public class ContactController {

    private final EmailService emailService;

    public ContactController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping
    public ResponseEntity<?> sendContact(@RequestBody Map<String, String> body) {
        try {
            String name    = body.getOrDefault("name",    "Onbekend");
            String email   = body.getOrDefault("email",   "");
            String subject = body.getOrDefault("subject", "Geen onderwerp");
            String message = body.getOrDefault("message", "");

            if (message.isBlank()) {
                log.info("Contactbericht mislukt: leeg bericht van {} ({})", name, email);
                return ResponseEntity.badRequest().body("Vul een bericht in");
            }

            emailService.sendContactEmail(name, email, subject, message);
            log.info("Contactbericht verzonden van {} ({})", name, email);
            return ResponseEntity.ok("Bericht verzonden");
        } catch (Exception e) {
            log.info("Fout bij verzenden contactbericht van {}: {}", body.getOrDefault("email", ""), e.getMessage());
            return ResponseEntity.status(500).body("Verzenden mislukt: " + e.getMessage());
        }
    }
}