package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.BuddyScore;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.BuddyScoreRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/buddy")
public class BuddyScoreController {

    private final BuddyScoreRepository buddyScoreRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public BuddyScoreController(BuddyScoreRepository buddyScoreRepository,
                                UserRepository userRepository,
                                JwtService jwtService) {
        this.buddyScoreRepository = buddyScoreRepository;
        this.userRepository       = userRepository;
        this.jwtService           = jwtService;
    }

    // Gebruikers zoeken op naam
    @GetMapping("/gebruikers/zoeken")
    public ResponseEntity<?> zoekGebruikers(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam("naam") String naam) {
        try {
            User huidig = getUserFromHeader(authHeader);

            List<Map<String, String>> resultaten = userRepository.findAll().stream()
                    .filter(u -> !u.getEmail().equals(huidig.getEmail()))
                    .filter(u -> u.getName().toLowerCase().contains(naam.toLowerCase()))
                    .map(u -> {
                        Map<String, String> m = new HashMap<>();
                        m.put("naam",  u.getName());
                        m.put("email", u.getEmail());
                        return m;
                    })
                    .collect(Collectors.toList());

            return ResponseEntity.ok(resultaten);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Buddy score opslaan
    @PostMapping("/score")
    public ResponseEntity<?> saveBuddyScore(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, Object> body) {
        try {
            User user = getUserFromHeader(authHeader);

            LocalDate date    = LocalDate.parse((String) body.get("date"));
            String blockKey   = (String) body.get("blockKey");
            String scoreType  = (String) body.get("scoreType");
            String user1Score = (String) body.get("user1Score");
            String user2Score = (String) body.get("user2Score");
            String user2Naam  = (String) body.get("user2Naam");
            String user2Email = (String) body.get("user2Email");
            boolean scaled    = body.get("scaled") != null && (boolean) body.get("scaled");

            String combinedScore = berekenCombinedScore(user1Score, user2Score, scoreType);

            Optional<BuddyScore> bestaand = buddyScoreRepository
                    .findByDateAndBlockKeyAndUser1Email(date, blockKey, user.getEmail());

            BuddyScore buddyScore = bestaand.orElse(new BuddyScore());
            buddyScore.setDate(date);
            buddyScore.setBlockKey(blockKey);
            buddyScore.setScoreType(scoreType);
            buddyScore.setUser1Email(user.getEmail());
            buddyScore.setUser1Naam(user.getName());
            buddyScore.setUser1Score(user1Score);
            buddyScore.setUser2Email(user2Email);
            buddyScore.setUser2Naam(user2Naam);
            buddyScore.setUser2Score(user2Score);
            buddyScore.setCombinedScore(combinedScore);
            buddyScore.setScaled(scaled);

            buddyScoreRepository.save(buddyScore);
            return ResponseEntity.ok("Buddy score opgeslagen!");

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Buddy score aanpassen
    @PutMapping("/score/{id}")
    public ResponseEntity<?> updateBuddyScore(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        try {
            User user = getUserFromHeader(authHeader);

            BuddyScore buddyScore = buddyScoreRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));

            boolean isUser1 = user.getEmail().equals(buddyScore.getUser1Email());
            boolean isUser2 = user.getEmail().equals(buddyScore.getUser2Email());

            if (!isUser1 && !isUser2) {
                return ResponseEntity.status(403).body("Geen toegang");
            }

            String user1Score = (String) body.get("user1Score");
            String user2Score = (String) body.get("user2Score");

            buddyScore.setUser1Score(user1Score);
            buddyScore.setUser2Score(user2Score);
            buddyScore.setCombinedScore(
                    berekenCombinedScore(user1Score, user2Score, buddyScore.getScoreType())
            );

            buddyScoreRepository.save(buddyScore);
            return ResponseEntity.ok("Buddy score bijgewerkt!");

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Buddy scores voor leaderboard ophalen
    @GetMapping("/scores/{date}/{blockKey}")
    public ResponseEntity<?> getBuddyScores(
            @PathVariable String date,
            @PathVariable String blockKey) {
        try {
            LocalDate localDate = LocalDate.parse(date);
            List<BuddyScore> scores = buddyScoreRepository
                    .findByDateAndBlockKey(localDate, blockKey);

            List<Map<String, Object>> resultaten = scores.stream().map(s -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id",            s.getId());
                m.put("user1Naam",     s.getUser1Naam());
                m.put("user1Score",    s.getUser1Score());
                m.put("user2Naam",     s.getUser2Naam());
                m.put("user2Score",    s.getUser2Score());
                m.put("combinedScore", s.getCombinedScore());
                m.put("scoreType",     s.getScoreType());
                m.put("scaled",        s.isScaled());
                return m;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(resultaten);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Eigen buddy score ophalen voor een blok
    @GetMapping("/score/{date}/{blockKey}")
    public ResponseEntity<?> getEigenBuddyScore(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable String date,
            @PathVariable String blockKey) {
        try {
            User user = getUserFromHeader(authHeader);
            LocalDate localDate = LocalDate.parse(date);

            Optional<BuddyScore> alsUser1 = buddyScoreRepository
                    .findByDateAndBlockKeyAndUser1Email(localDate, blockKey, user.getEmail());
            if (alsUser1.isPresent()) return ResponseEntity.ok(alsUser1.get());

            Optional<BuddyScore> alsUser2 = buddyScoreRepository
                    .findByDateAndBlockKeyAndUser2Email(localDate, blockKey, user.getEmail());
            if (alsUser2.isPresent()) return ResponseEntity.ok(alsUser2.get());

            return ResponseEntity.ok(Map.of("status", "geen"));

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Combined score berekenen
    private String berekenCombinedScore(String score1, String score2, String scoreType) {
        if (score1 == null || score2 == null) return score1;

        if ("kg".equals(scoreType) || "reps".equals(scoreType) || "meter".equals(scoreType)) {
            try {
                double s1     = Double.parseDouble(score1);
                double s2     = Double.parseDouble(score2);
                double totaal = s1 + s2;
                return totaal % 1 == 0
                        ? String.valueOf((int) totaal)
                        : String.valueOf(totaal);
            } catch (Exception e) {
                return score1;
            }
        }

        return score1; // voor tijd en rondes — gedeelde score
    }

    private User getUserFromHeader(String authHeader) {
        String token = authHeader.substring(7);
        String email = jwtService.extractEmail(token);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Gebruiker niet gevonden"));
    }
}