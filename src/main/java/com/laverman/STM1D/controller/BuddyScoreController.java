package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.BuddyScore;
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
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/buddy")
public class BuddyScoreController {

    private final BuddyScoreRepository buddyScoreRepository;
    private final UserRepository userRepository;
    private final ScoreRepository scoreRepository;
    private final JwtService jwtService;

    public BuddyScoreController(BuddyScoreRepository buddyScoreRepository,
                                UserRepository userRepository,
                                ScoreRepository scoreRepository,
                                JwtService jwtService) {
        this.buddyScoreRepository = buddyScoreRepository;
        this.userRepository       = userRepository;
        this.scoreRepository      = scoreRepository;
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

            String combinedScore = berekenCombinedScore(
                    scoreType, user1Score, user2Score, user3Score, user4Score);

            // Zoek bestaande of maak nieuw
            boolean isNieuw = false;
            Optional<BuddyScore> bestaand = buddyScoreRepository
                    .findByDateAndBlockKeyAndUser1Email(date, blockKey, user.getEmail());

            if (bestaand.isEmpty()) isNieuw = true;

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
            log.info("Buddy score opgeslagen door {} voor {}/{}", user.getEmail(), date, blockKey);

            // Trainingen teller omhoog voor buddy's — alleen bij nieuwe score
            if (isNieuw) {
                verhoogTrainingenTeller(date, blockKey, combinedScore, scaled,
                        user2Email, user3Email, user4Email);
            }

            return ResponseEntity.ok(Map.of("id", bs.getId(), "bericht", "Buddy score opgeslagen!"));

        } catch (Exception e) {
            log.info("Fout bij opslaan buddy score: {}", e.getMessage());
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

            boolean toegang = user.getEmail().equals(bs.getUser1Email())
                    || user.getEmail().equals(bs.getUser2Email())
                    || user.getEmail().equals(bs.getUser3Email())
                    || user.getEmail().equals(bs.getUser4Email());

            if (!toegang) {
                log.info("Ongeautoriseerde buddy score update door {} voor id {}", user.getEmail(), id);
                return ResponseEntity.status(403).body("Geen toegang");
            }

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
            log.info("Buddy score bijgewerkt door {} voor id {}", user.getEmail(), id);
            return ResponseEntity.ok("Buddy score bijgewerkt!");

        } catch (Exception e) {
            log.info("Fout bij bijwerken buddy score {}: {}", id, e.getMessage());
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
                m.put("combinedScore", s.getCombinedScore());
                m.put("scoreType",     s.getScoreType());
                m.put("scaled",        s.isScaled());

                List<String> namen = new ArrayList<>();
                List<Map<String, String>> deelnemers = new ArrayList<>();

                voegDeelnemerToe(namen, deelnemers, s.getUser1Naam(), s.getUser1Score());
                voegDeelnemerToe(namen, deelnemers, s.getUser2Naam(), s.getUser2Score());
                voegDeelnemerToe(namen, deelnemers, s.getUser3Naam(), s.getUser3Score());
                voegDeelnemerToe(namen, deelnemers, s.getUser4Naam(), s.getUser4Score());

                m.put("namen",      String.join(" & ", namen));
                m.put("deelnemers", deelnemers);
                return m;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(resultaten);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Eigen buddy score ophalen — genormaliseerd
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
            if (alsUser1.isPresent()) {
                return ResponseEntity.ok(maakGenormaliseerdeResponse(alsUser1.get(), user.getEmail()));
            }

            Optional<BuddyScore> alsUser2 = buddyScoreRepository
                    .findByDateAndBlockKeyAndUser2Email(localDate, blockKey, user.getEmail());
            if (alsUser2.isPresent()) {
                return ResponseEntity.ok(maakGenormaliseerdeResponse(alsUser2.get(), user.getEmail()));
            }

            List<BuddyScore> alleScores = buddyScoreRepository
                    .findByDateAndBlockKey(localDate, blockKey);
            for (BuddyScore bs : alleScores) {
                if (user.getEmail().equals(bs.getUser3Email()) ||
                        user.getEmail().equals(bs.getUser4Email())) {
                    return ResponseEntity.ok(maakGenormaliseerdeResponse(bs, user.getEmail()));
                }
            }

            return ResponseEntity.ok(Map.of("status", "geen"));

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Trainingen teller verhogen voor buddy's ──────
    private void verhoogTrainingenTeller(LocalDate date, String blockKey,
                                         String combinedScore, boolean scaled,
                                         String email2, String email3, String email4) {

        for (String email : new String[]{email2, email3, email4}) {
            if (email == null || email.isBlank()) continue;

            userRepository.findByEmail(email).ifPresent(buddyUser -> {
                // Check of deze user al een score heeft op deze dag
                List<Score> bestaandeScores = scoreRepository
                        .findByUserAndDate(buddyUser, date);

                if (bestaandeScores.isEmpty()) {
                    // Eerste training van de dag — maak een score aan
                    Score nieuweScore = new Score();
                    nieuweScore.setUser(buddyUser);
                    nieuweScore.setDate(date);
                    nieuweScore.setBlockKey(blockKey + "_buddy");
                    nieuweScore.setScoreValue(combinedScore);
                    nieuweScore.setScaled(scaled);
                    scoreRepository.save(nieuweScore);
                }
            });
        }
    }

    // Genormaliseerde response
    private Map<String, Object> maakGenormaliseerdeResponse(BuddyScore bs, String userEmail) {
        Map<String, Object> m = new HashMap<>();
        m.put("isCaptain", userEmail.equals(bs.getUser1Email()));
        m.put("id",        bs.getId());
        m.put("scoreType", bs.getScoreType());
        m.put("scaled",    bs.isScaled());

        String eigenScore;
        List<Map<String, String>> buddies = new ArrayList<>();

        if (userEmail.equals(bs.getUser1Email())) {
            eigenScore = bs.getUser1Score();
            voegBuddyToe(buddies, bs.getUser2Naam(), bs.getUser2Email(), bs.getUser2Score());
            voegBuddyToe(buddies, bs.getUser3Naam(), bs.getUser3Email(), bs.getUser3Score());
            voegBuddyToe(buddies, bs.getUser4Naam(), bs.getUser4Email(), bs.getUser4Score());
        } else if (userEmail.equals(bs.getUser2Email())) {
            eigenScore = bs.getUser2Score();
            voegBuddyToe(buddies, bs.getUser1Naam(), bs.getUser1Email(), bs.getUser1Score());
            voegBuddyToe(buddies, bs.getUser3Naam(), bs.getUser3Email(), bs.getUser3Score());
            voegBuddyToe(buddies, bs.getUser4Naam(), bs.getUser4Email(), bs.getUser4Score());
        } else if (userEmail.equals(bs.getUser3Email())) {
            eigenScore = bs.getUser3Score();
            voegBuddyToe(buddies, bs.getUser1Naam(), bs.getUser1Email(), bs.getUser1Score());
            voegBuddyToe(buddies, bs.getUser2Naam(), bs.getUser2Email(), bs.getUser2Score());
            voegBuddyToe(buddies, bs.getUser4Naam(), bs.getUser4Email(), bs.getUser4Score());
        } else {
            eigenScore = bs.getUser4Score();
            voegBuddyToe(buddies, bs.getUser1Naam(), bs.getUser1Email(), bs.getUser1Score());
            voegBuddyToe(buddies, bs.getUser2Naam(), bs.getUser2Email(), bs.getUser2Score());
            voegBuddyToe(buddies, bs.getUser3Naam(), bs.getUser3Email(), bs.getUser3Score());
        }

        m.put("eigenScore",    eigenScore);
        m.put("buddies",       buddies);
        m.put("combinedScore", bs.getCombinedScore());
        m.put("user1Score",    eigenScore);
        m.put("user1Naam",     getUserNaam(userEmail));
        m.put("user2Naam",     buddies.size() > 0 ? buddies.get(0).get("naam")  : null);
        m.put("user2Email",    buddies.size() > 0 ? buddies.get(0).get("email") : null);
        m.put("user2Score",    buddies.size() > 0 ? buddies.get(0).get("score") : null);
        m.put("user3Naam",     buddies.size() > 1 ? buddies.get(1).get("naam")  : null);
        m.put("user3Email",    buddies.size() > 1 ? buddies.get(1).get("email") : null);
        m.put("user3Score",    buddies.size() > 1 ? buddies.get(1).get("score") : null);
        m.put("user4Naam",     buddies.size() > 2 ? buddies.get(2).get("naam")  : null);
        m.put("user4Email",    buddies.size() > 2 ? buddies.get(2).get("email") : null);
        m.put("user4Score",    buddies.size() > 2 ? buddies.get(2).get("score") : null);

        return m;
    }

    private void voegBuddyToe(List<Map<String, String>> buddies,
                              String naam, String email, String score) {
        if (naam == null) return;
        Map<String, String> b = new HashMap<>();
        b.put("naam",  naam);
        b.put("email", email != null ? email : "");
        b.put("score", score != null ? score : "");
        buddies.add(b);
    }

    private void voegDeelnemerToe(List<String> namen,
                                  List<Map<String, String>> deelnemers,
                                  String naam, String score) {
        if (naam == null) return;
        namen.add(naam);
        Map<String, String> d = new HashMap<>();
        d.put("naam",  naam);
        d.put("score", score != null ? score : "");
        deelnemers.add(d);
    }

    private String getUserNaam(String email) {
        return userRepository.findByEmail(email)
                .map(User::getName)
                .orElse(email);
    }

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
        return s1 != null ? s1 : "0";
    }

    private User getUserFromHeader(String authHeader) {
        String token = authHeader.substring(7);
        String email = jwtService.extractEmail(token);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Gebruiker niet gevonden"));
    }
}
