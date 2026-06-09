package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.Score;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.BuddyScoreRepository;
import com.laverman.STM1D.repository.ScoreRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/scores")
public class ScoreController {

    private final ScoreRepository scoreRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final BuddyScoreRepository buddyScoreRepository;

    public ScoreController(ScoreRepository scoreRepository,
                           UserRepository userRepository,
                           JwtService jwtService,
                           BuddyScoreRepository buddyScoreRepository) {
        this.scoreRepository      = scoreRepository;
        this.userRepository       = userRepository;
        this.jwtService           = jwtService;
        this.buddyScoreRepository = buddyScoreRepository;
    }

    // Score opslaan of updaten
    @PostMapping
    public ResponseEntity<?> saveScore(@RequestHeader("Authorization") String authHeader,
                                       @RequestBody Map<String, Object> body) {
        try {
            User user         = getUserFromHeader(authHeader);
            LocalDate date    = LocalDate.parse((String) body.get("date"));
            String blockKey   = (String) body.get("blockKey");
            String scoreValue = (String) body.get("scoreValue");
            boolean scaled    = body.get("scaled") != null && (boolean) body.get("scaled");

            Score score = scoreRepository
                    .findByUserAndDateAndBlockKey(user, date, blockKey)
                    .orElse(new Score());

            score.setUser(user);
            score.setDate(date);
            score.setBlockKey(blockKey);
            score.setScoreValue(scoreValue);
            score.setScaled(scaled);

            scoreRepository.save(score);
            log.info("Score opgeslagen voor {} op {} - blok: {}", user.getEmail(), date, blockKey);
            return ResponseEntity.ok("Score opgeslagen");
        } catch (Exception e) {
            log.info("Fout bij opslaan score: {}", e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Alle scores van ingelogde gebruiker voor een dag ophalen
    @GetMapping("/{date}")
    public ResponseEntity<?> getScores(@RequestHeader("Authorization") String authHeader,
                                       @PathVariable String date) {
        try {
            User user = getUserFromHeader(authHeader);
            LocalDate localDate = LocalDate.parse(date);

            List<Score> scores = scoreRepository.findByUserAndDate(user, localDate);

            Map<String, Object> result = new HashMap<>();
            scores.forEach(s -> {
                Map<String, Object> scoreData = new HashMap<>();
                scoreData.put("scoreValue", s.getScoreValue());
                scoreData.put("scaled",     s.isScaled());
                result.put(s.getBlockKey(), scoreData);
            });

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.info("Fout bij ophalen scores: {}", e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Leaderboard voor een specifiek blok op een dag
    @GetMapping("/{date}/{blockKey}/leaderboard")
    public ResponseEntity<?> getLeaderboard(@PathVariable String date,
                                            @PathVariable String blockKey) {
        try {
            LocalDate localDate = LocalDate.parse(date);
            List<Score> scores  = scoreRepository.findByDateAndBlockKey(localDate, blockKey);

            // Haal buddy emails op voor dit blok — die filteren we uit normale leaderboard
            var buddyScores = buddyScoreRepository.findByDateAndBlockKey(localDate, blockKey);

            // Verzamel alle emails die als buddy score gelogd zijn
            java.util.Set<String> buddyEmails = new java.util.HashSet<>();
            buddyScores.forEach(b -> {
                if (b.getUser1Email() != null) buddyEmails.add(b.getUser1Email());
                if (b.getUser2Email() != null) buddyEmails.add(b.getUser2Email());
            });

            List<Map<String, Object>> rx = scores.stream()
                    .filter(s -> !s.isScaled())
                    .filter(s -> !buddyEmails.contains(s.getUser().getEmail()))
                    .map(s -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("name",       s.getUser().getName());
                        m.put("scoreValue", s.getScoreValue());
                        m.put("scaled",     false);
                        m.put("gender",     s.getUser().getGender() != null ? s.getUser().getGender() : "");
                        m.put("email", s.getUser().getEmail());
                        return m;
                    })
                    .collect(java.util.stream.Collectors.toList());

            List<Map<String, Object>> scaled = scores.stream()
                    .filter(Score::isScaled)
                    .filter(s -> !buddyEmails.contains(s.getUser().getEmail()))
                    .map(s -> {
                        Map<String, Object> m = new HashMap<>();
                        m.put("name",       s.getUser().getName());
                        m.put("scoreValue", s.getScoreValue());
                        m.put("scaled",     true);
                        m.put("gender",     s.getUser().getGender() != null ? s.getUser().getGender() : "");
                        m.put("email", s.getUser().getEmail());
                        return m;
                    })
                    .collect(java.util.stream.Collectors.toList());

            Map<String, Object> result = new HashMap<>();
            result.put("rx",     rx);
            result.put("scaled", scaled);

            return ResponseEntity.ok(result);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Totaal aantal unieke trainingsdagen voor ingelogde gebruiker
    @GetMapping("/stats/trainingen")
    public ResponseEntity<?> getTrainingenCount(@RequestHeader("Authorization") String authHeader) {
        try {
            User user = getUserFromHeader(authHeader);
            long totaal = scoreRepository.countUniekeDagenMetScore(user);
            return ResponseEntity.ok(Map.of("totaal", totaal));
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