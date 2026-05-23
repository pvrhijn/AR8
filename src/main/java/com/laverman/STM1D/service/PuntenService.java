package com.laverman.STM1D.service;

import com.laverman.STM1D.model.Score;
import tools.jackson.databind.ObjectMapper;
import com.laverman.STM1D.model.TrainingsPlan;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.EventRegistratieRepository;
import com.laverman.STM1D.repository.ScoreRepository;
import com.laverman.STM1D.repository.TrainingsPlanRepository;
import com.laverman.STM1D.repository.UserRepository;
import org.springframework.stereotype.Service;


import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PuntenService {

    private final ScoreRepository scoreRepository;
    private final EventRegistratieRepository registratieRepository;
    private final UserRepository userRepository;
    private final TrainingsPlanRepository trainingsplanRepository;
    private final ObjectMapper objectMapper;

    public PuntenService(ScoreRepository scoreRepository,
                         EventRegistratieRepository registratieRepository,
                         UserRepository userRepository,
                         TrainingsPlanRepository trainingsplanRepository,
                         ObjectMapper objectMapper) {
        this.scoreRepository          = scoreRepository;
        this.registratieRepository    = registratieRepository;
        this.userRepository           = userRepository;
        this.trainingsplanRepository  = trainingsplanRepository;
        this.objectMapper             = objectMapper;
    }

    // ─── Level drempelwaarden ─────────────────────────
    private static final int[] LEVEL_DREMPELS = {
            0, 25, 60, 105, 160, 225, 300, 385, 480, 585,
            700, 825, 960, 1105, 1260, 1425, 1600, 1785, 1980, 2185,
            2400, 2625, 2860, 3105, 3360, 3625, 3900, 4185, 4480, 4785,
            5100, 5425, 5760, 6105, 6460, 6825, 7200, 7585, 7980, 8385,
            8800, 9225, 9660, 10105, 10560, 11025, 11500, 11985, 12480, 12985
    };

    private static final String[] LEVEL_NAMEN = {
            "Rookie", "Beginner", "Newcomer", "Initiate", "Prospect",
            "Trainee", "Apprentice", "Contender", "Challenger", "Competitor",
            "Athlete", "Fighter", "Warrior", "Grinder", "Hustler",
            "Builder", "Climber", "Pusher", "Driver", "Scout",
            "Soldier", "Veteran", "Guardian", "Enforcer", "Bronze I",
            "Iron", "Steel", "Bronze II", "Bronze III", "Silver I",
            "Silver II", "Silver III", "Gold I", "Gold II", "Gold III",
            "Platinum I", "Platinum II", "Platinum III", "Diamond I", "Diamond II",
            "Diamond III", "Master I", "Master II", "Master III", "Elite I",
            "Elite II", "Elite III", "Champion", "AR-8 Legend", "Always Ready"
    };

    // ─── Bereken punten voor een gebruiker ────────────
    public int berekenPunten(User user) {
        List<Score> alleScores = scoreRepository.findByUser(user);

        int punten = 0;

        // Groepeer scores per datum
        Map<LocalDate, List<Score>> perDag = alleScores.stream()
                .collect(Collectors.groupingBy(Score::getDate));

        for (Map.Entry<LocalDate, List<Score>> dagEntry : perDag.entrySet()) {
            LocalDate datum     = dagEntry.getKey();
            List<Score> dagScores = dagEntry.getValue();

            // Filter event ranking scores eruit
            List<Score> echteScores = dagScores.stream()
                    .filter(s -> !s.getBlockKey().startsWith("event_ranking_"))
                    .filter(s -> s.getScoreValue() != null && !s.getScoreValue().isEmpty())
                    .collect(Collectors.toList());

            if (echteScores.isEmpty()) continue;

            // +1 punt per ingevuld blokje of vinkje
            punten += echteScores.size();

            // Bonus: check of ALLE blokjes van die dag compleet zijn
            try {
                Optional<TrainingsPlan> planOpt = trainingsplanRepository.findByDate(datum);
                if (planOpt.isPresent()) {
                    TrainingsPlan plan = planOpt.get();
                    int totaalBlokjes  = telTotaalBlokjes(plan);

                    if (totaalBlokjes > 0) {
                        // Tel ingevulde score blokjes (niet vinkjes)
                        long scoreBlokjesIngevuld = echteScores.stream()
                                .filter(s -> !s.getBlockKey().startsWith("vinkje_"))
                                .count();

                        // Tel ingevulde vinkjes
                        long vinkjesIngevuld = echteScores.stream()
                                .filter(s -> s.getBlockKey().startsWith("vinkje_"))
                                .count();

                        // Totaal ingevuld moet gelijk zijn aan totaal blokjes
                        if (totaalBlokjes >= 3 && (scoreBlokjesIngevuld + vinkjesIngevuld) >= totaalBlokjes) {
                            punten += 5;
                        }
                    }
                }
            } catch (Exception e) {
                // Bonus niet geven als plan niet geladen kan worden
            }
        }

        // Event punten — 25 per event met ranking ingevuld
        long eventPunten = registratieRepository
                .findByCaptainEmail(user.getEmail()).stream()
                .filter(r -> r.isRankingIngevuld()).count() * 25;

        long alsLid = 0;
        alsLid += registratieRepository.findByLid2Email(user.getEmail()).stream().filter(r -> r.isRankingIngevuld()).count();
        alsLid += registratieRepository.findByLid3Email(user.getEmail()).stream().filter(r -> r.isRankingIngevuld()).count();
        alsLid += registratieRepository.findByLid4Email(user.getEmail()).stream().filter(r -> r.isRankingIngevuld()).count();

        punten += (int)(eventPunten + alsLid * 25);

        return punten;
    }

    // ─── Tel totaal blokjes van een dag ───────────────
    @SuppressWarnings("unchecked")
    private int telTotaalBlokjes(TrainingsPlan plan) {
        int totaal = 0;

        // Warming up telt als 1 vinkje blokje
        if (plan.getWarmup() != null && !plan.getWarmup().isBlank()) totaal++;

        // Accessory telt als 1 vinkje blokje
        if (plan.getCooling() != null && !plan.getCooling().isBlank()) totaal++;

        // Blokken
        try {
            if (plan.getBlocksJson() != null) {
                List<Map<String, Object>> blocks = objectMapper.readValue(
                        plan.getBlocksJson(),
                        objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class)
                );
                totaal += blocks.size();
            }
        } catch (Exception e) {
            // Stil falen
        }

        return totaal;
    }

    // ─── Level helpers ────────────────────────────────
    public int getLevelVanPunten(int punten) {
        for (int i = LEVEL_DREMPELS.length - 1; i >= 0; i--) {
            if (punten >= LEVEL_DREMPELS[i]) return i + 1;
        }
        return 1;
    }

    public String getLevelNaamVanPunten(int punten) {
        int level = getLevelVanPunten(punten);
        return LEVEL_NAMEN[Math.min(level - 1, LEVEL_NAMEN.length - 1)];
    }

    public int getPuntenVoorVolgendLevel(int punten) {
        int level = getLevelVanPunten(punten);
        if (level >= LEVEL_DREMPELS.length) return 0;
        return LEVEL_DREMPELS[level] - punten;
    }

    public static String[] getLevelNamen()   { return LEVEL_NAMEN; }
    public static int[]    getLevelDrempels() { return LEVEL_DREMPELS; }
}