package com.laverman.STM1D.controller;

import com.laverman.STM1D.model.Note;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.NoteRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/notes")
public class NoteController {

    private final NoteRepository noteRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    public NoteController(NoteRepository noteRepository,
                          UserRepository userRepository,
                          JwtService jwtService) {
        this.noteRepository = noteRepository;
        this.userRepository = userRepository;
        this.jwtService     = jwtService;
    }

    // Notitie ophalen voor een dag
    @GetMapping("/{date}")
    public ResponseEntity<?> getNote(@RequestHeader("Authorization") String authHeader,
                                     @PathVariable String date) {
        try {
            User user = getUserFromHeader(authHeader);
            LocalDate localDate = LocalDate.parse(date);

            Optional<Note> note = noteRepository.findByUserAndDate(user, localDate);

            if (note.isPresent()) {
                return ResponseEntity.ok(Map.of(
                        "content", note.get().getContent(),
                        "date",    date
                ));
            } else {
                return ResponseEntity.ok(Map.of("content", "", "date", date));
            }
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Alle datums met notities ophalen
    @GetMapping("/datums")
    public ResponseEntity<?> getDatums(@RequestHeader("Authorization") String authHeader) {
        try {
            User user = getUserFromHeader(authHeader);
            List<Note> notes = noteRepository.findByUser(user);
            List<String> datums = notes.stream()
                    .map(n -> n.getDate().toString())
                    .toList();
            return ResponseEntity.ok(datums);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Notitie opslaan of updaten
    @PostMapping
    public ResponseEntity<?> saveNote(@RequestHeader("Authorization") String authHeader,
                                      @RequestBody Map<String, String> body) {
        try {
            User user = getUserFromHeader(authHeader);
            LocalDate date = LocalDate.parse(body.get("date"));
            String content = body.get("content");

            Note note = noteRepository.findByUserAndDate(user, date)
                    .orElse(new Note());

            note.setUser(user);
            note.setDate(date);
            note.setContent(content);

            noteRepository.save(note);
            return ResponseEntity.ok("Notitie opgeslagen");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Notitie verwijderen
    @DeleteMapping("/{date}")
    public ResponseEntity<?> deleteNote(@RequestHeader("Authorization") String authHeader,
                                        @PathVariable String date) {
        try {
            User user = getUserFromHeader(authHeader);
            LocalDate localDate = LocalDate.parse(date);

            Optional<Note> note = noteRepository.findByUserAndDate(user, localDate);

            if (note.isPresent()) {
                noteRepository.delete(note.get());
                return ResponseEntity.ok("Notitie verwijderd");
            } else {
                return ResponseEntity.status(404).body("Geen notitie gevonden");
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