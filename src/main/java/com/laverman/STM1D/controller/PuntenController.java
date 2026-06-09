package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.Score;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.ScoreRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import com.laverman.STM1D.service.PuntenService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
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
        this.puntenService   = puntenService;
        this.scoreRepository = scoreRepository;
        this.userRepository  = userRepository;
        this.jwtService      = jwtService;
    }

    // ─── Eigen punten + level ─────────────────────────
    @Transactional
    @GetMapping
    public ResponseEntity<?> getPunten(
            @RequestHeader("Authorization") String authHeader) {
        try {
            User user    = getUserFromHeader(authHeader);
            int punten   = puntenService.berekenPunten(user);
            int level    = puntenService.getLevelVanPunten(punten);
            String naam  = puntenService.getLevelNaamVanPunten(punten);
            int volgende = puntenService.getPuntenVoorVolgendLevel(punten);

            return ResponseEntity.ok(Map.of(
                    "punten",            punten,
                    "level",             level,
                    "levelNaam",         naam,
                    "puntenVoorVolgend", volgende
            ));
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Maandelijks leaderboard top 5 ───────────────
    @Transactional
    @GetMapping("/leaderboard")
    public ResponseEntity<?> getLeaderboard(
            @RequestHeader("Authorization") String authHeader) {
        try {
            User huidigUser = getUserFromHeader(authHeader);

            // Maandnaam in het Nederlands
            YearMonth huidigeMaand = YearMonth.now();
            String maandNaam = huidigeMaand.getMonth()
                    .getDisplayName(TextStyle.FULL, new java.util.Locale("nl", "NL"));
            maandNaam = maandNaam.substring(0, 1).toUpperCase() + maandNaam.substring(1);

            List<User> alleUsers = userRepository.findAll();

            // Bereken maandpunten per gebruiker en sorteer
            List<Map<String, Object>> leaderboard = alleUsers.stream()
                    .map(user -> {
                        int punten   = puntenService.berekenPuntenDezeMaand(user);
                        int totaal   = puntenService.berekenPunten(user);
                        int level    = puntenService.getLevelVanPunten(totaal);
                        String levelNaam = puntenService.getLevelNaamVanPunten(totaal);
                        Map<String, Object> entry = new HashMap<>();
                        entry.put("naam",      user.getName());
                        entry.put("punten",    punten);
                        entry.put("level",     level);
                        entry.put("levelNaam", levelNaam);
                        entry.put("isEigen",   user.getEmail().equals(huidigUser.getEmail()));
                        return entry;
                    })
                    .filter(e -> (int) e.get("punten") > 0)
                    .sorted((a, b) -> Integer.compare((int) b.get("punten"), (int) a.get("punten")))
                    .limit(5)
                    .collect(Collectors.toList());

            // Voeg positie toe
            for (int i = 0; i < leaderboard.size(); i++) {
                leaderboard.get(i).put("positie", i + 1);
            }

            return ResponseEntity.ok(Map.of(
                    "maand",       maandNaam,
                    "leaderboard", leaderboard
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
            User user       = getUserFromHeader(authHeader);
            String date     = body.get("date");
            String blockKey = body.get("blockKey");

            if (date == null || blockKey == null) {
                log.info("Vinkje opslaan mislukt: date of blockKey ontbreekt voor {}", user.getEmail());
                return ResponseEntity.badRequest().body("date en blockKey zijn verplicht");
            }

            String vinkjeKey = blockKey.startsWith("vinkje_") ? blockKey : "vinkje_" + blockKey;

            Optional<Score> bestaand = scoreRepository
                    .findByUserAndDateAndBlockKey(user, LocalDate.parse(date), vinkjeKey);

            if (bestaand.isPresent()) {
                scoreRepository.delete(bestaand.get());
                log.info("Vinkje verwijderd voor {} op {}/{}", user.getEmail(), date, blockKey);
                return ResponseEntity.ok(Map.of("status", "verwijderd"));
            } else {
                Score score = new Score();
                score.setUser(user);
                score.setDate(LocalDate.parse(date));
                score.setBlockKey(vinkjeKey);
                score.setScoreValue("gedaan");
                score.setScaled(false);
                scoreRepository.save(score);
                log.info("Vinkje opgeslagen voor {} op {}/{}", user.getEmail(), date, blockKey);
                return ResponseEntity.ok(Map.of("status", "opgeslagen"));
            }

        } catch (Exception e) {
            log.info("Fout bij opslaan vinkje: {}", e.getMessage());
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