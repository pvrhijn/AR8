package com.laverman.STM1D.controller;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.laverman.STM1D.model.*;
import com.laverman.STM1D.repository.EventRegistratieRepository;
import com.laverman.STM1D.repository.EventRepository;
import com.laverman.STM1D.repository.ScoreRepository;
import com.laverman.STM1D.repository.UserRepository;
import com.laverman.STM1D.service.JwtService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventRepository eventRepository;
    private final EventRegistratieRepository registratieRepository;
    private final UserRepository userRepository;
    private final ScoreRepository scoreRepository;
    private final JwtService jwtService;
    private final Cloudinary cloudinary;

    public EventController(EventRepository eventRepository,
                           EventRegistratieRepository registratieRepository,
                           UserRepository userRepository,
                           ScoreRepository scoreRepository,
                           JwtService jwtService,
                           Cloudinary cloudinary) {
        this.eventRepository       = eventRepository;
        this.registratieRepository = registratieRepository;
        this.userRepository        = userRepository;
        this.scoreRepository       = scoreRepository;
        this.jwtService            = jwtService;
        this.cloudinary            = cloudinary;
    }

    // ─── Alle events ophalen ──────────────────────────
    @Transactional(readOnly = true)
    @GetMapping
    public ResponseEntity<?> getAllEvents(
            @RequestHeader("Authorization") String authHeader) {
        try {
            getUserFromHeader(authHeader);
            List<Event> events = eventRepository.findAllOrderByEarliestDate();

            List<Map<String, Object>> resultaat = events.stream().map(e -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id",          e.getId());
                m.put("naam",        e.getNaam());
                m.put("locatie",     e.getLocatie());
                m.put("beschrijving", e.getBeschrijving());
                m.put("fotoUrl",     e.getFotoUrl());
                m.put("datums",      formatDatums(e.getDatums()));
                return m;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(resultaat);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Event aanmaken — ADMIN only ──────────────────
    @Transactional
    @PostMapping("/aanmaken")
    public ResponseEntity<?> aanmaken(
            @RequestHeader("Authorization") String authHeader,
            @RequestParam("naam") String naam,
            @RequestParam("locatie") String locatie,
            @RequestParam(value = "beschrijving", required = false) String beschrijving,
            @RequestParam("datums") String datumsStr,
            @RequestParam("foto") MultipartFile foto) {
        try {
            User user = getUserFromHeader(authHeader);
            if (user.getRole() != Role.ADMIN) {
                log.info("Ongeautoriseerde toegang bij event aanmaken door: {}", user.getEmail());
                return ResponseEntity.status(403).body("Geen toegang");
            }

            Map uploadResult = cloudinary.uploader().upload(
                    foto.getBytes(),
                    ObjectUtils.asMap("folder", "ar8-events", "resource_type", "image")
            );

            Set<LocalDate> datums = Arrays.stream(datumsStr.split(","))
                    .map(String::trim).map(LocalDate::parse).collect(Collectors.toSet());

            Event event = new Event();
            event.setNaam(naam);
            event.setLocatie(locatie);
            event.setBeschrijving(beschrijving);
            event.setDatums(datums);
            event.setFotoUrl((String) uploadResult.get("secure_url"));
            event.setFotoPublicId((String) uploadResult.get("public_id"));

            eventRepository.save(event);
            log.info("Event aangemaakt door {} - naam: {}", user.getEmail(), naam);
            return ResponseEntity.ok(Map.of("id", event.getId(), "bericht", "Event aangemaakt!"));

        } catch (Exception e) {
            log.info("Fout bij aanmaken event: {}", e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Event verwijderen — ADMIN only ───────────────
    @Transactional
    @DeleteMapping("/{id}")
    public ResponseEntity<?> verwijderen(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {
        try {
            User user = getUserFromHeader(authHeader);
            if (user.getRole() != Role.ADMIN) {
                log.info("Ongeautoriseerde toegang bij event verwijderen door: {}", user.getEmail());
                return ResponseEntity.status(403).body("Geen toegang");
            }

            Event event = eventRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Event niet gevonden"));

            if (event.getFotoPublicId() != null)
                cloudinary.uploader().destroy(event.getFotoPublicId(), ObjectUtils.emptyMap());

            registratieRepository.findByEvent(event).forEach(r -> {
                try {
                    if (r.getCaptainFotoPublicId() != null)  cloudinary.uploader().destroy(r.getCaptainFotoPublicId(),  ObjectUtils.emptyMap());
                    if (r.getLid2FotoPublicId()    != null)  cloudinary.uploader().destroy(r.getLid2FotoPublicId(),     ObjectUtils.emptyMap());
                    if (r.getLid3FotoPublicId()    != null)  cloudinary.uploader().destroy(r.getLid3FotoPublicId(),     ObjectUtils.emptyMap());
                    if (r.getLid4FotoPublicId()    != null)  cloudinary.uploader().destroy(r.getLid4FotoPublicId(),     ObjectUtils.emptyMap());
                    if (r.getGroepsFotoPublicId()  != null)  cloudinary.uploader().destroy(r.getGroepsFotoPublicId(),   ObjectUtils.emptyMap());
                } catch (Exception ignored) {}
            });

            registratieRepository.deleteAll(registratieRepository.findByEvent(event));
            eventRepository.delete(event);
            log.info("Event {} verwijderd door {}", id, user.getEmail());
            return ResponseEntity.ok("Event verwijderd");

        } catch (Exception e) {
            log.info("Fout bij verwijderen event {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Registreren voor event ───────────────────────
    @Transactional
    @PostMapping("/{id}/registreren")
    public ResponseEntity<?> registreren(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestParam("type") String type,
            @RequestParam("teamnaam") String teamnaam,
            @RequestParam("divisie") String divisie,
            @RequestParam("captainFoto") MultipartFile captainFoto,
            @RequestParam(value = "groepsFoto",  required = false, defaultValue = "false") String groepsFotoStr,
            @RequestParam(value = "lid2Naam",    required = false) String lid2Naam,
            @RequestParam(value = "lid2Email",   required = false) String lid2Email,
            @RequestParam(value = "lid2Foto",    required = false) MultipartFile lid2Foto,
            @RequestParam(value = "lid3Naam",    required = false) String lid3Naam,
            @RequestParam(value = "lid3Email",   required = false) String lid3Email,
            @RequestParam(value = "lid3Foto",    required = false) MultipartFile lid3Foto,
            @RequestParam(value = "lid4Naam",    required = false) String lid4Naam,
            @RequestParam(value = "lid4Email",   required = false) String lid4Email,
            @RequestParam(value = "lid4Foto",    required = false) MultipartFile lid4Foto) {
        try {
            User user = getUserFromHeader(authHeader);
            log.info("Gebruiker {} registreert voor event {} als {}", user.getEmail(), id, type);
            Event event = eventRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Event niet gevonden"));

            Map captainUpload = cloudinary.uploader().upload(captainFoto.getBytes(),
                    ObjectUtils.asMap("folder", "ar8-event-registraties", "resource_type", "image"));

            EventRegistratie reg = new EventRegistratie();
            reg.setEvent(event);
            reg.setType(type);
            reg.setNaam(teamnaam);
            reg.setDivisie(divisie);
            reg.setCaptainEmail(user.getEmail());
            reg.setCaptainNaam(user.getName());
            reg.setCaptainFotoUrl((String) captainUpload.get("secure_url"));
            reg.setCaptainFotoPublicId((String) captainUpload.get("public_id"));
            reg.setGroepsFoto("true".equals(groepsFotoStr));

            if (lid2Naam != null && !lid2Naam.isBlank()) {
                reg.setLid2Naam(lid2Naam); reg.setLid2Email(lid2Email);
                if (lid2Foto != null && !lid2Foto.isEmpty()) {
                    Map u = cloudinary.uploader().upload(lid2Foto.getBytes(), ObjectUtils.asMap("folder", "ar8-event-registraties", "resource_type", "image"));
                    reg.setLid2FotoUrl((String) u.get("secure_url")); reg.setLid2FotoPublicId((String) u.get("public_id"));
                }
            }
            if (lid3Naam != null && !lid3Naam.isBlank()) {
                reg.setLid3Naam(lid3Naam); reg.setLid3Email(lid3Email);
                if (lid3Foto != null && !lid3Foto.isEmpty()) {
                    Map u = cloudinary.uploader().upload(lid3Foto.getBytes(), ObjectUtils.asMap("folder", "ar8-event-registraties", "resource_type", "image"));
                    reg.setLid3FotoUrl((String) u.get("secure_url")); reg.setLid3FotoPublicId((String) u.get("public_id"));
                }
            }
            if (lid4Naam != null && !lid4Naam.isBlank()) {
                reg.setLid4Naam(lid4Naam); reg.setLid4Email(lid4Email);
                if (lid4Foto != null && !lid4Foto.isEmpty()) {
                    Map u = cloudinary.uploader().upload(lid4Foto.getBytes(), ObjectUtils.asMap("folder", "ar8-event-registraties", "resource_type", "image"));
                    reg.setLid4FotoUrl((String) u.get("secure_url")); reg.setLid4FotoPublicId((String) u.get("public_id"));
                }
            }

            registratieRepository.save(reg);
            log.info("Registratie aangemaakt door {} voor event {}", user.getEmail(), id);
            return ResponseEntity.ok(Map.of("id", reg.getId(), "bericht", "Geregistreerd!"));

        } catch (Exception e) {
            log.info("Fout bij registreren voor event {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Eindranking invullen ─────────────────────────
    @Transactional
    @PutMapping("/registratie/{id}/ranking")
    public ResponseEntity<?> rankingInvullen(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        try {
            User user = getUserFromHeader(authHeader);

            EventRegistratie reg = registratieRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));

            if (!user.getEmail().equals(reg.getCaptainEmail())) {
                log.info("Ongeautoriseerde ranking invullen: {} probeert registratie {} aan te passen", user.getEmail(), id);
                return ResponseEntity.status(403).body("Alleen de captain mag de ranking invullen");
            }

            reg.setEindranking((String) body.get("eindranking"));
            reg.setRankingIngevuld(true);
            reg.setRankingIngevuldOp(LocalDateTime.now());
            registratieRepository.save(reg);

            verhoogEventsTeller(reg);
            log.info("Ranking ingevuld voor registratie {} door {}", id, user.getEmail());
            return ResponseEntity.ok("Ranking opgeslagen!");

        } catch (Exception e) {
            log.info("Fout bij invullen ranking voor registratie {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Atleten ophalen per event ────────────────────
    @Transactional(readOnly = true)
    @GetMapping("/{id}/atleten")
    public ResponseEntity<?> getAtleten(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {
        try {
            getUserFromHeader(authHeader);
            Event event = eventRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Event niet gevonden"));

            List<EventRegistratie> alleRegistraties = registratieRepository.findByEvent(event);

            Map<String, Object> resultaat = new HashMap<>();
            resultaat.put("eventNaam",    event.getNaam());
            resultaat.put("eventFotoUrl", event.getFotoUrl());
            resultaat.put("datums",       formatDatums(event.getDatums()));

            for (String type : List.of("individueel", "buddy", "team")) {
                List<Map<String, Object>> lijst = alleRegistraties.stream()
                        .filter(r -> type.equals(r.getType()))
                        .map(r -> {
                            Map<String, Object> m = new HashMap<>();
                            m.put("id",              r.getId());
                            m.put("naam",            r.getNaam());
                            m.put("divisie",         r.getDivisie());
                            m.put("captainNaam",     r.getCaptainNaam());
                            m.put("captainEmail",    r.getCaptainEmail());
                            m.put("captainFotoUrl",  r.getCaptainFotoUrl());
                            m.put("eindranking",     r.getEindranking());
                            m.put("rankingIngevuld", r.isRankingIngevuld());
                            m.put("groepsFoto",      r.isGroepsFoto());
                            List<Map<String, String>> leden = new ArrayList<>();
                            voegLidToe(leden, r.getLid2Naam(), r.getLid2Email(), r.getLid2FotoUrl());
                            voegLidToe(leden, r.getLid3Naam(), r.getLid3Email(), r.getLid3FotoUrl());
                            voegLidToe(leden, r.getLid4Naam(), r.getLid4Email(), r.getLid4FotoUrl());
                            m.put("leden", leden);
                            return m;
                        }).collect(Collectors.toList());
                resultaat.put(type, lijst);
            }
            return ResponseEntity.ok(resultaat);

        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Eigen registraties ophalen ───────────────────
    @Transactional(readOnly = true)
    @GetMapping("/mijn-registraties")
    public ResponseEntity<?> getMijnRegistraties(
            @RequestHeader("Authorization") String authHeader) {
        try {
            User user = getUserFromHeader(authHeader);
            Set<Long> gezieneIds = new HashSet<>();
            List<EventRegistratie> alleRegistraties = new ArrayList<>();

            for (EventRegistratie r : registratieRepository.findByCaptainEmail(user.getEmail()))
                if (gezieneIds.add(r.getId())) alleRegistraties.add(r);
            for (EventRegistratie r : registratieRepository.findByLid2Email(user.getEmail()))
                if (gezieneIds.add(r.getId())) alleRegistraties.add(r);
            for (EventRegistratie r : registratieRepository.findByLid3Email(user.getEmail()))
                if (gezieneIds.add(r.getId())) alleRegistraties.add(r);
            for (EventRegistratie r : registratieRepository.findByLid4Email(user.getEmail()))
                if (gezieneIds.add(r.getId())) alleRegistraties.add(r);

            List<Map<String, Object>> resultaat = alleRegistraties.stream().map(r -> {
                Map<String, Object> m = new HashMap<>();
                m.put("id",              r.getId());
                m.put("eventId",         r.getEvent().getId());
                m.put("eventNaam",       r.getEvent().getNaam());
                m.put("eventFotoUrl",    r.getEvent().getFotoUrl());
                m.put("type",            r.getType());
                m.put("naam",            r.getNaam());
                m.put("divisie",         r.getDivisie());
                m.put("eindranking",     r.getEindranking());
                m.put("rankingIngevuld", r.isRankingIngevuld());
                m.put("datums",          formatDatums(r.getEvent().getDatums()));
                return m;
            }).collect(Collectors.toList());

            return ResponseEntity.ok(resultaat);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Eigen foto updaten ───────────────────────────
    @Transactional
    @PutMapping("/registratie/{id}/foto")
    public ResponseEntity<?> updateFoto(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestParam("foto") MultipartFile foto,
            @RequestParam(value = "lidNummer", required = false, defaultValue = "captain") String lidNummer) {
        try {
            User user = getUserFromHeader(authHeader);
            EventRegistratie reg = registratieRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));

            boolean magUpdaten = false;
            String teVerwijderenPublicId = null;

            switch (lidNummer) {
                case "captain" -> { if (user.getEmail().equals(reg.getCaptainEmail())) { magUpdaten = true; teVerwijderenPublicId = reg.getCaptainFotoPublicId(); } }
                case "lid2"    -> { if (user.getEmail().equals(reg.getLid2Email()))    { magUpdaten = true; teVerwijderenPublicId = reg.getLid2FotoPublicId(); } }
                case "lid3"    -> { if (user.getEmail().equals(reg.getLid3Email()))    { magUpdaten = true; teVerwijderenPublicId = reg.getLid3FotoPublicId(); } }
                case "lid4"    -> { if (user.getEmail().equals(reg.getLid4Email()))    { magUpdaten = true; teVerwijderenPublicId = reg.getLid4FotoPublicId(); } }
                case "groep"   -> { if (user.getEmail().equals(reg.getCaptainEmail())) { magUpdaten = true; teVerwijderenPublicId = reg.getGroepsFotoPublicId(); } }
            }

            if (!magUpdaten) {
                log.info("Ongeautoriseerde foto aanpassing door {} voor registratie {} (lid: {})", user.getEmail(), id, lidNummer);
                return ResponseEntity.status(403).body("Je mag alleen je eigen foto aanpassen");
            }

            if (teVerwijderenPublicId != null)
                cloudinary.uploader().destroy(teVerwijderenPublicId, ObjectUtils.emptyMap());

            Map uploadResult = cloudinary.uploader().upload(foto.getBytes(),
                    ObjectUtils.asMap("folder", "ar8-event-registraties", "resource_type", "image"));
            String nieuweUrl      = (String) uploadResult.get("secure_url");
            String nieuwePublicId = (String) uploadResult.get("public_id");

            switch (lidNummer) {
                case "captain" -> { reg.setCaptainFotoUrl(nieuweUrl);  reg.setCaptainFotoPublicId(nieuwePublicId); }
                case "lid2"    -> { reg.setLid2FotoUrl(nieuweUrl);     reg.setLid2FotoPublicId(nieuwePublicId); }
                case "lid3"    -> { reg.setLid3FotoUrl(nieuweUrl);     reg.setLid3FotoPublicId(nieuwePublicId); }
                case "lid4"    -> { reg.setLid4FotoUrl(nieuweUrl);     reg.setLid4FotoPublicId(nieuwePublicId); }
                case "groep"   -> { reg.setGroepsFotoUrl(nieuweUrl);   reg.setGroepsFotoPublicId(nieuwePublicId); }
            }

            registratieRepository.save(reg);
            log.info("Foto bijgewerkt voor registratie {} door {} (lid: {})", id, user.getEmail(), lidNummer);
            return ResponseEntity.ok(Map.of("fotoUrl", nieuweUrl));
        } catch (Exception e) {
            log.info("Fout bij bijwerken foto voor registratie {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Gegevens aanpassen — captain only ───────────
    @Transactional
    @PutMapping("/registratie/{id}/gegevens")
    public ResponseEntity<?> updateGegevens(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        try {
            User user = getUserFromHeader(authHeader);
            EventRegistratie reg = registratieRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));

            if (!user.getEmail().equals(reg.getCaptainEmail())) {
                log.info("Ongeautoriseerde gegevens aanpassing door {} voor registratie {}", user.getEmail(), id);
                return ResponseEntity.status(403).body("Alleen de captain mag gegevens aanpassen");
            }

            if (body.containsKey("naam"))    reg.setNaam((String) body.get("naam"));
            if (body.containsKey("divisie")) reg.setDivisie((String) body.get("divisie"));
            if (body.containsKey("lid2Naam")) reg.setLid2Naam((String) body.get("lid2Naam"));
            if (body.containsKey("lid3Naam")) reg.setLid3Naam((String) body.get("lid3Naam"));
            if (body.containsKey("lid4Naam")) reg.setLid4Naam((String) body.get("lid4Naam"));

            if (body.containsKey("lid2Email") && body.get("lid2Email") != null && !((String) body.get("lid2Email")).isBlank())
                reg.setLid2Email((String) body.get("lid2Email"));
            if (body.containsKey("lid3Email") && body.get("lid3Email") != null && !((String) body.get("lid3Email")).isBlank())
                reg.setLid3Email((String) body.get("lid3Email"));
            if (body.containsKey("lid4Email") && body.get("lid4Email") != null && !((String) body.get("lid4Email")).isBlank())
                reg.setLid4Email((String) body.get("lid4Email"));

            registratieRepository.save(reg);
            log.info("Registratie gegevens aangepast door {} voor registratie {}", user.getEmail(), id);
            return ResponseEntity.ok("Gegevens aangepast");
        } catch (Exception e) {
            log.info("Fout bij aanpassen gegevens registratie {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Registratie verwijderen — captain only ───────
    @Transactional
    @DeleteMapping("/registratie/{id}")
    public ResponseEntity<?> verwijderRegistratie(
            @RequestHeader("Authorization") String authHeader,
            @PathVariable Long id) {
        try {
            User user = getUserFromHeader(authHeader);
            EventRegistratie reg = registratieRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Niet gevonden"));

            if (!user.getEmail().equals(reg.getCaptainEmail())) {
                log.info("Ongeautoriseerde registratie verwijdering door {} voor registratie {}", user.getEmail(), id);
                return ResponseEntity.status(403).body("Alleen de captain mag de registratie verwijderen");
            }

            List<String> publicIds = new ArrayList<>();
            publicIds.add(reg.getCaptainFotoPublicId());
            publicIds.add(reg.getLid2FotoPublicId());
            publicIds.add(reg.getLid3FotoPublicId());
            publicIds.add(reg.getLid4FotoPublicId());
            publicIds.add(reg.getGroepsFotoPublicId());

            for (String publicId : publicIds) {
                try { cloudinary.uploader().destroy(publicId, ObjectUtils.emptyMap()); }
                catch (Exception ignored) {}
            }

            registratieRepository.delete(reg);
            log.info("Registratie {} verwijderd door {}", id, user.getEmail());
            return ResponseEntity.ok("Registratie verwijderd");
        } catch (Exception e) {
            log.info("Fout bij verwijderen registratie {}: {}", id, e.getMessage());
            return ResponseEntity.status(500).body("Fout: " + e.getMessage());
        }
    }

    // ─── Helpers ──────────────────────────────────────
    private void verhoogEventsTeller(EventRegistratie reg) {
        List<String> emails = new ArrayList<>();
        emails.add(reg.getCaptainEmail());
        if (reg.getLid2Email() != null) emails.add(reg.getLid2Email());
        if (reg.getLid3Email() != null) emails.add(reg.getLid3Email());
        if (reg.getLid4Email() != null) emails.add(reg.getLid4Email());

        for (String email : emails) {
            userRepository.findByEmail(email).ifPresent(u -> {
                Score s = new Score();
                s.setUser(u);
                s.setDate(LocalDate.now());
                s.setBlockKey("event_ranking_" + reg.getId());
                s.setScoreValue(reg.getEindranking());
                s.setScaled(false);
                scoreRepository.save(s);
            });
        }
    }

    private void voegLidToe(List<Map<String, String>> leden,
                            String naam, String email, String fotoUrl) {
        if (naam == null) return;
        Map<String, String> lid = new HashMap<>();
        lid.put("naam",    naam);
        lid.put("email",   email   != null ? email   : "");
        lid.put("fotoUrl", fotoUrl != null ? fotoUrl : "");
        leden.add(lid);
    }

    private String formatDatums(Set<LocalDate> datums) {
        if (datums == null || datums.isEmpty()) return "";
        String[] maanden = {"januari","februari","maart","april","mei","juni",
                "juli","augustus","september","oktober","november","december"};
        List<LocalDate> gesorteerd = new ArrayList<>(datums);
        gesorteerd.sort(Comparator.naturalOrder());
        LocalDate eerste = gesorteerd.get(0);
        LocalDate laatste = gesorteerd.get(gesorteerd.size() - 1);
        if (gesorteerd.size() == 1)
            return eerste.getDayOfMonth() + " " + maanden[eerste.getMonthValue() - 1] + " " + eerste.getYear();
        if (eerste.getMonth() == laatste.getMonth()) {
            String dagen = gesorteerd.stream().map(d -> String.valueOf(d.getDayOfMonth())).collect(Collectors.joining("-"));
            return dagen + " " + maanden[eerste.getMonthValue() - 1] + " " + eerste.getYear();
        }
        return gesorteerd.stream().map(d -> d.getDayOfMonth() + " " + maanden[d.getMonthValue() - 1])
                .collect(Collectors.joining(", ")) + " " + eerste.getYear();
    }

    private User getUserFromHeader(String authHeader) {
        String token = authHeader.substring(7);
        String email = jwtService.extractEmail(token);
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Gebruiker niet gevonden"));
    }
}