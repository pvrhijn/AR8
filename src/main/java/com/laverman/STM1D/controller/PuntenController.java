package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.Score;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.ScoreRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import com.laverman.STM1D.service.PuntenService;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/punten")
public class PuntenController {

    private final PuntenService puntenService;
    private final ScoreRepository scoreRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public PuntenController(PuntenService puntenService,
                            ScoreRepository scoreRepository,
                            UserRepository userRepository,
                            JwtService jwtService) {
        this.puntenService  = puntenService;
        this.scoreRepository = scoreRepository;
        this.userRepository  = userRepository;
        this.jwtService      = jwtService;
    }

    // ─── Punten + level ophalen ───────────────────────
    @Transactional
    @GetMapping
    public ResponseEntity<?> getPunten(
            @RequestHeader("Authorization") String authHeader) {
        try {
            User user   = getUserFromHeader(authHeader);
            int punten  = puntenService.berekenPunten(user);
            int level   = puntenService.getLevelVanPunten(punten);
            String naam = puntenService.getLevelNaamVanPunten(punten);
            int volgende = puntenService.getPuntenVoorVolgendLevel(punten);

            return ResponseEntity.ok(Map.of(
                    "punten",              punten,
                    "level",               level,
                    "levelNaam",           naam,
                    "puntenVoorVolgend",   volgende
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Vinkje opslaan ───────────────────────────────
    @Transactional
    @PostMapping("/vinkje")
    public ResponseEntity<?> vinkjeOpslaan(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, String> body) {
        try {
            User user      = getUserFromHeader(authHeader);
            String date    = body.get("date");
            String blockKey = body.get("blockKey");

            if (date == null || blockKey == null) {
                return ResponseEntity.badRequest().body("date en blockKey zijn verplicht");
            }

            // Vinkje blockKey altijd prefixen met vinkje_
            String vinkjeKey = blockKey.startsWith("vinkje_") ? blockKey : "vinkje_" + blockKey;

            // Check of al bestaat
            Optional<Score> bestaand = scoreRepository
                    .findByUserAndDateAndBlockKey(user, LocalDate.parse(date), vinkjeKey);

            if (bestaand.isPresent()) {
                // Toggle — verwijder vinkje
                scoreRepository.delete(bestaand.get());
                return ResponseEntity.ok(Map.of("status", "verwijderd"));
            } else {
                // Nieuw vinkje
                Score score = new Score();
                score.setUser(user);
                score.setDate(LocalDate.parse(date));
                score.setBlockKey(vinkjeKey);
                score.setScoreValue("gedaan");
                score.setScaled(false);
                scoreRepository.save(score);
                return ResponseEntity.ok(Map.of("status", "opgeslagen"));
            }

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    private User getUserFromHeader(String authHeader) {
        String token = authHeader.substring(7);
        String email = jwtService.extractEmail(token);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Gebruiker niet gevonden"));
    }
}