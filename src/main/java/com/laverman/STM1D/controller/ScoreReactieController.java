package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.ScoreReactie;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.ScoreReactieRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reacties")
public class ScoreReactieController {

    private final ScoreReactieRepository reactieRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public ScoreReactieController(ScoreReactieRepository reactieRepository,
                                  UserRepository userRepository,
                                  JwtService jwtService) {
        this.reactieRepository = reactieRepository;
        this.userRepository    = userRepository;
        this.jwtService        = jwtService;
    }

    // Reactie toevoegen of verwijderen (toggle)
    @PostMapping("/toggle")
    public ResponseEntity<?> toggleReactie(
            @RequestHeader("Authorization") String authHeader,
            @RequestBody Map<String, Object> body) {
        try {
            User reactor = getUserFromHeader(authHeader);

            LocalDate date    = LocalDate.parse((String) body.get("date"));
            String blockKey   = (String) body.get("blockKey");
            String doelEmail  = (String) body.get("doelEmail");
            String emoji      = (String) body.get("emoji");

            // Mag niet op eigen score reageren
            if (reactor.getEmail().equals(doelEmail)) {
                return ResponseEntity.badRequest().body("Je kunt niet op je eigen score reageren");
            }

            Optional<ScoreReactie> bestaand = reactieRepository
                    .findByDateAndBlockKeyAndDoelEmailAndReactorEmailAndEmoji(
                            date, blockKey, doelEmail, reactor.getEmail(), emoji);

            if (bestaand.isPresent()) {
                // Verwijder reactie
                reactieRepository.delete(bestaand.get());
                return ResponseEntity.ok(Map.of("actie", "verwijderd", "emoji", emoji));
            } else {
                // Voeg reactie toe
                ScoreReactie reactie = new ScoreReactie();
                reactie.setDate(date);
                reactie.setBlockKey(blockKey);
                reactie.setDoelEmail(doelEmail);
                reactie.setReactorEmail(reactor.getEmail());
                reactie.setEmoji(emoji);
                reactieRepository.save(reactie);
                return ResponseEntity.ok(Map.of("actie", "toegevoegd", "emoji", emoji));
            }

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Alle reacties ophalen voor een blok op een dag
    @GetMapping("/{date}/{blockKey}")
    public ResponseEntity<?> getReacties(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable String date,
            @PathVariable String blockKey) {
        try {
            User reactor = getUserFromHeader(authHeader);
            LocalDate localDate = LocalDate.parse(date);

            List<ScoreReactie> reacties = reactieRepository
                    .findByDateAndBlockKey(localDate, blockKey);

            // Groepeer per doelEmail en emoji
            // { doelEmail -> { emoji -> { count, heeftGereageerd } } }
            Map<String, Map<String, Object>> resultaat = new HashMap<>();

            reacties.forEach(r -> {
                resultaat.computeIfAbsent(r.getDoelEmail(), k -> new HashMap<>());
                Map<String, Object> emojiMap = resultaat.get(r.getDoelEmail());

                emojiMap.computeIfAbsent(r.getEmoji(), k ->
                        new HashMap<>(Map.of("count", 0, "heeftGereageerd", false)));

                Map<String, Object> emojiData = (Map<String, Object>) emojiMap.get(r.getEmoji());
                emojiData.put("count", (int) emojiData.get("count") + 1);

                if (r.getReactorEmail().equals(reactor.getEmail())) {
                    emojiData.put("heeftGereageerd", true);
                }
            });

            return ResponseEntity.ok(resultaat);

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