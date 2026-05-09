package com.laverman.STM1D.controller;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.laverman.STM1D.model.AtleetAanmelding;
import com.laverman.STM1D.model.Role;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.AtleetAanmeldingRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/atleet")
public class AtleetAanmeldingController {

    private final AtleetAanmeldingRepository atleetRepository;
    private final UserRepository userRepository;
    private final JwtService jwtService;
    private final Cloudinary cloudinary;

    public AtleetAanmeldingController(AtleetAanmeldingRepository atleetRepository,
                                      UserRepository userRepository,
                                      JwtService jwtService,
                                      Cloudinary cloudinary) {
        this.atleetRepository = atleetRepository;
        this.userRepository   = userRepository;
        this.jwtService       = jwtService;
        this.cloudinary       = cloudinary;
    }

    @PostMapping("/aanmelden")
    public ResponseEntity<?> aanmelden(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam("naam")               String naam,
            @RequestParam("leeftijd")           String leeftijd,
            @RequestParam("locatie")            String locatie,
            @RequestParam("sportachtergrond")   String sportachtergrond,
            @RequestParam("favorieteMovement")  String favorieteMovement,
            @RequestParam("minsteMovement")     String minsteMovement,
            @RequestParam(value = "wedstrijdervaring", required = false) String wedstrijdervaring,
            @RequestParam("doel")               String doel,
            @RequestParam("motivatie")          String motivatie,
            @RequestParam(value = "instagram", required = false) String instagram,
            @RequestParam("foto")               MultipartFile foto) {
        try {
            User user = getUserFromHeader(authHeader);

            if (foto.getSize() > 10 * 1024 * 1024) {
                return ResponseEntity.badRequest().body("Foto mag maximaal 10MB zijn");
            }

            Map uploadResult = cloudinary.uploader().upload(
                    foto.getBytes(),
                    ObjectUtils.asMap(
                            "folder",        "ar8-atleten",
                            "resource_type", "image"
                    )
            );

            String fotoUrl      = (String) uploadResult.get("secure_url");
            String fotoPublicId = (String) uploadResult.get("public_id");

            AtleetAanmelding aanmelding = new AtleetAanmelding();
            aanmelding.setNaam(naam);
            aanmelding.setLeeftijd(leeftijd);
            aanmelding.setLocatie(locatie);
            aanmelding.setSportachtergrond(sportachtergrond);
            aanmelding.setFavorieteMovement(favorieteMovement);
            aanmelding.setMinsteMovement(minsteMovement);
            aanmelding.setWedstrijdervaring(wedstrijdervaring);
            aanmelding.setDoel(doel);
            aanmelding.setMotivatie(motivatie);
            aanmelding.setInstagram(instagram);
            aanmelding.setFotoUrl(fotoUrl);
            aanmelding.setFotoPublicId(fotoPublicId);
            aanmelding.setUserEmail(user.getEmail());

            atleetRepository.save(aanmelding);
            return ResponseEntity.ok("Aanmelding ingediend!");

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    @GetMapping("/aanmeldingen")
    public ResponseEntity<?> getAanmeldingen(
            @RequestHeader("Authorization") String authHeader) {
        try {
            User user = getUserFromHeader(authHeader);
            if (user.getRole() != Role.ADMIN) {
                return ResponseEntity.status(403).body("Geen toegang");
            }
            return ResponseEntity.ok(atleetRepository.findAllByOrderByAangemeldOpDesc());
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    @PutMapping("/aanmeldingen/{id}/goedkeuren")
    public ResponseEntity<?> goedkeuren(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {
        try {
            User user = getUserFromHeader(authHeader);
            if (user.getRole() != Role.ADMIN) {
                return ResponseEntity.status(403).body("Geen toegang");
            }
            AtleetAanmelding a = atleetRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));
            a.setGoedgekeurd(true);
            a.setAfgewezen(false);
            atleetRepository.save(a);
            return ResponseEntity.ok("Goedgekeurd");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Aanpassing vereist — atleet kan opnieuw aanmelden
    @PutMapping("/aanmeldingen/{id}/afwijzen")
    public ResponseEntity<?> afwijzen(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {
        try {
            User user = getUserFromHeader(authHeader);
            if (user.getRole() != Role.ADMIN) {
                return ResponseEntity.status(403).body("Geen toegang");
            }
            AtleetAanmelding a = atleetRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));
            a.setGoedgekeurd(false);
            a.setAfgewezen(true);
            atleetRepository.save(a);
            return ResponseEntity.ok("Afgewezen");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // Afkeuren + verwijderen — voor onzin
    @DeleteMapping("/aanmeldingen/{id}")
    public ResponseEntity<?> verwijderen(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {
        try {
            User user = getUserFromHeader(authHeader);
            if (user.getRole() != Role.ADMIN) {
                return ResponseEntity.status(403).body("Geen toegang");
            }
            AtleetAanmelding a = atleetRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));
            if (a.getFotoPublicId() != null) {
                cloudinary.uploader().destroy(a.getFotoPublicId(), ObjectUtils.emptyMap());
            }
            atleetRepository.delete(a);
            return ResponseEntity.ok("Verwijderd");
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    @GetMapping("/status")
    public ResponseEntity<?> getStatus(@RequestHeader("Authorization") String authHeader) {
        try {
            User user = getUserFromHeader(authHeader);
            List<AtleetAanmelding> aanmeldingen = atleetRepository.findAllByOrderByAangemeldOpDesc();
            return aanmeldingen.stream()
                    .filter(a -> user.getEmail().equalsIgnoreCase(a.getUserEmail()))
                    .findFirst()
                    .map(a -> ResponseEntity.ok(Map.of(
                            "status", a.isGoedgekeurd() ? "goedgekeurd" :
                                    a.isAfgewezen()   ? "afgewezen"   : "behandeling"
                    )))
                    .orElse(ResponseEntity.ok(Map.of("status", "geen")));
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