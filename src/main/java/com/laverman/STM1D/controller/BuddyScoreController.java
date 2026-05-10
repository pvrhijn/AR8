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

    // Buddy score opslaan — max 4 deelnemers
    @PostMapping("/score")
    public ResponseEntity<?> saveBuddyScore(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, Object> body) {
        try {
            User user = getUserFromHeader(authHeader);

            LocalDate date    = LocalDate.parse((String) body.get("date"));
            String blockKey   = (String) body.get("blockKey");
            String scoreType  = (String) body.get("scoreType");
            boolean scaled    = body.get("scaled") != null && (boolean) body.get("scaled");

            String user1Score = (String) body.get("user1Score");
            String user2Naam  = (String) body.get("user2Naam");
            String user2Email = (String) body.get("user2Email");
            String user2Score = (String) body.get("user2Score");
            String user3Naam  = (String) body.get("user3Naam");
            String user3Email = (String) body.get("user3Email");
            String user3Score = (String) body.get("user3Score");
            String user4Naam  = (String) body.get("user4Naam");
            String user4Email = (String) body.get("user4Email");
            String user4Score = (String) body.get("user4Score");

            // Bereken combined score
            String combinedScore = berekenCombinedScore(
                    scoreType, user1Score, user2Score, user3Score, user4Score);

            // Zoek bestaande of maak nieuw
            Optional<BuddyScore> bestaand = buddyScoreRepository
                    .findByDateAndBlockKeyAndUser1Email(date, blockKey, user.getEmail());

            BuddyScore bs = bestaand.orElse(new BuddyScore());
            bs.setDate(date);
            bs.setBlockKey(blockKey);
            bs.setScoreType(scoreType);
            bs.setScaled(scaled);
            bs.setUser1Email(user.getEmail());
            bs.setUser1Naam(user.getName());
            bs.setUser1Score(user1Score);
            bs.setUser2Naam(user2Naam);
            bs.setUser2Email(user2Email);
            bs.setUser2Score(user2Score);
            bs.setUser3Naam(user3Naam);
            bs.setUser3Email(user3Email);
            bs.setUser3Score(user3Score);
            bs.setUser4Naam(user4Naam);
            bs.setUser4Email(user4Email);
            bs.setUser4Score(user4Score);
            bs.setCombinedScore(combinedScore);

            buddyScoreRepository.save(bs);
            return ResponseEntity.ok(Map.of("id", bs.getId(), "bericht", "Buddy score opgeslagen!"));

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

            BuddyScore bs = buddyScoreRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));

            // Check toegang
            boolean toegang = user.getEmail().equals(bs.getUser1Email())
                    || user.getEmail().equals(bs.getUser2Email())
                    || user.getEmail().equals(bs.getUser3Email())
                    || user.getEmail().equals(bs.getUser4Email());

            if (!toegang) return ResponseEntity.status(403).body("Geen toegang");

            String user1Score = (String) body.get("user1Score");
            String user2Score = (String) body.get("user2Score");
            String user3Score = (String) body.get("user3Score");
            String user4Score = (String) body.get("user4Score");

            bs.setUser1Score(user1Score);
            bs.setUser2Score(user2Score);
            bs.setUser3Score(user3Score);
            bs.setUser4Score(user4Score);
            bs.setCombinedScore(berekenCombinedScore(
                    bs.getScoreType(), user1Score, user2Score, user3Score, user4Score));

            buddyScoreRepository.save(bs);
            return ResponseEntity.ok("Buddy score bijgewerkt!");

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Buddy scores voor leaderboard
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
                m.put("combinedScore", s.getCombinedScore());
                m.put("scoreType",     s.getScoreType());
                m.put("scaled",        s.isScaled());

                // Bouw namen string
                List<String> namen = new ArrayList<>();
                List<Map<String, String>> deelnemers = new ArrayList<>();

                if (s.getUser1Naam() != null) {
                    namen.add(s.getUser1Naam());
                    Map<String, String> d = new HashMap<>();
                    d.put("naam", s.getUser1Naam());
                    d.put("score", s.getUser1Score() != null ? s.getUser1Score() : "");
                    deelnemers.add(d);
                }
                if (s.getUser2Naam() != null) {
                    namen.add(s.getUser2Naam());
                    Map<String, String> d = new HashMap<>();
                    d.put("naam", s.getUser2Naam());
                    d.put("score", s.getUser2Score() != null ? s.getUser2Score() : "");
                    deelnemers.add(d);
                }
                if (s.getUser3Naam() != null) {
                    namen.add(s.getUser3Naam());
                    Map<String, String> d = new HashMap<>();
                    d.put("naam", s.getUser3Naam());
                    d.put("score", s.getUser3Score() != null ? s.getUser3Score() : "");
                    deelnemers.add(d);
                }
                if (s.getUser4Naam() != null) {
                    namen.add(s.getUser4Naam());
                    Map<String, String> d = new HashMap<>();
                    d.put("naam", s.getUser4Naam());
                    d.put("score", s.getUser4Score() != null ? s.getUser4Score() : "");
                    deelnemers.add(d);
                }

                m.put("namen",      String.join(" & ", namen));
                m.put("deelnemers", deelnemers);
                return m;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(resultaten);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Eigen buddy score ophalen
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
    private String berekenCombinedScore(String scoreType,
                                        String s1, String s2, String s3, String s4) {

        if ("kg".equals(scoreType)) {
            double totaal = 0;
            for (String s : new String[]{s1, s2, s3, s4}) {
                try {
                    if (s != null && !s.isBlank()) totaal += Double.parseDouble(s);
                } catch (Exception ignored) {}
            }
            return totaal % 1 == 0
                    ? String.valueOf((int) totaal)
                    : String.valueOf(totaal);
        }

        // Tijd, rondes, reps, meter — gedeelde score van user1
        return s1 != null ? s1 : "0";
    }

    private User getUserFromHeader(String authHeader) {
        String token = authHeader.substring(7);
        String email = jwtService.extractEmail(token);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Gebruiker niet gevonden"));
    }
}