package com.laverman.STM1D.service;

import com.laverman.STM1D.model.BuddyScore;
import com.laverman.STM1D.model.EventRegistratie;
import com.laverman.STM1D.model.Score;
import tools.jackson.databind.ObjectMapper;
import com.laverman.STM1D.model.TrainingsPlan;
import com.laverman.STM1D.model.User;
import com.laverman.STM1D.repository.BuddyScoreRepository;
import com.laverman.STM1D.repository.EventRegistratieRepository;
import com.laverman.STM1D.repository.ScoreRepository;
import com.laverman.STM1D.repository.TrainingsPlanRepository;
import com.laverman.STM1D.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PuntenService {

    private final ScoreRepository scoreRepository;
    private final EventRegistratieRepository registratieRepository;
    private final UserRepository userRepository;
    private final TrainingsPlanRepository trainingsplanRepository;
    private final BuddyScoreRepository buddyScoreRepository;
    private final ObjectMapper objectMapper;

    public PuntenService(ScoreRepository scoreRepository,
                         EventRegistratieRepository registratieRepository,
                         UserRepository userRepository,
                         TrainingsPlanRepository trainingsplanRepository,
                         BuddyScoreRepository buddyScoreRepository,
                         ObjectMapper objectMapper) {
        this.scoreRepository         = scoreRepository;
        this.registratieRepository   = registratieRepository;
        this.userRepository          = userRepository;
        this.trainingsplanRepository = trainingsplanRepository;
        this.buddyScoreRepository    = buddyScoreRepository;
        this.objectMapper            = objectMapper;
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

    // ─── Totaal punten (voor level) ───────────────────
    public int berekenPunten(User user) {
        return berekenPuntenVanaf(user, null);
    }

    // ─── Punten deze maand (voor leaderboard) ─────────
    public int berekenPuntenDezeMaand(User user) {
        YearMonth huidigeMaand = YearMonth.now();
        LocalDate van = huidigeMaand.atDay(1);
        LocalDate tot = huidigeMaand.atEndOfMonth();
        return berekenPuntenVanaf(user, new LocalDate[]{ van, tot });
    }

    // ─── Kern berekening ──────────────────────────────
    private int berekenPuntenVanaf(User user, LocalDate[] periode) {
        List<Score> alleScores = scoreRepository.findByUser(user);
        int punten = 0;

        // Filter scores op periode
        if (periode != null) {
            final LocalDate van = periode[0];
            final LocalDate tot = periode[1];
            alleScores = alleScores.stream()
                    .filter(s -> !s.getDate().isBefore(van) && !s.getDate().isAfter(tot))
                    .collect(Collectors.toList());
        }

        Map<LocalDate, List<Score>> perDag = alleScores.stream()
                .collect(Collectors.groupingBy(Score::getDate));

        // ─── Eigen scores ─────────────────────────────
        for (Map.Entry<LocalDate, List<Score>> dagEntry : perDag.entrySet()) {
            LocalDate datum       = dagEntry.getKey();
            List<Score> dagScores = dagEntry.getValue();

            List<Score> echteScores = dagScores.stream()
                    .filter(s -> !s.getBlockKey().startsWith("event_ranking_"))
                    .filter(s -> !s.getBlockKey().endsWith("_buddy"))
                    .filter(s -> s.getScoreValue() != null && !s.getScoreValue().isEmpty())
                    .collect(Collectors.toList());

            if (echteScores.isEmpty()) continue;
            punten += echteScores.size();

            try {
                Optional<TrainingsPlan> planOpt = trainingsplanRepository.findByDate(datum);
                if (planOpt.isPresent()) {
                    int totaalBlokjes = telTotaalBlokjes(planOpt.get());
                    if (totaalBlokjes > 0) {
                        long scoreBlokjes = echteScores.stream().filter(s -> !s.getBlockKey().startsWith("vinkje_")).count();
                        long vinkjes      = echteScores.stream().filter(s -> s.getBlockKey().startsWith("vinkje_")).count();
                        if (totaalBlokjes >= 3 && (scoreBlokjes + vinkjes) >= totaalBlokjes) punten += 5;
                    }
                }
            } catch (Exception e) { /* Bonus niet geven */ }
        }

        // ─── Buddy punten ─────────────────────────────
        List<BuddyScore> alsUser2 = buddyScoreRepository.findByUser2Email(user.getEmail());
        List<BuddyScore> alsUser3 = buddyScoreRepository.findByUser3Email(user.getEmail());
        List<BuddyScore> alsUser4 = buddyScoreRepository.findByUser4Email(user.getEmail());

        if (periode != null) {
            final LocalDate van = periode[0];
            final LocalDate tot = periode[1];
            alsUser2 = alsUser2.stream().filter(bs -> !bs.getDate().isBefore(van) && !bs.getDate().isAfter(tot)).collect(Collectors.toList());
            alsUser3 = alsUser3.stream().filter(bs -> !bs.getDate().isBefore(van) && !bs.getDate().isAfter(tot)).collect(Collectors.toList());
            alsUser4 = alsUser4.stream().filter(bs -> !bs.getDate().isBefore(van) && !bs.getDate().isAfter(tot)).collect(Collectors.toList());
        }

        Set<LocalDate> buddyDagen = new HashSet<>();
        for (BuddyScore bs : alsUser2) buddyDagen.add(bs.getDate());
        for (BuddyScore bs : alsUser3) buddyDagen.add(bs.getDate());
        for (BuddyScore bs : alsUser4) buddyDagen.add(bs.getDate());

        for (LocalDate buddyDag : buddyDagen) {
            List<Score> eigenScoresOpDag = perDag.getOrDefault(buddyDag, Collections.emptyList()).stream()
                    .filter(s -> !s.getBlockKey().startsWith("event_ranking_"))
                    .filter(s -> !s.getBlockKey().endsWith("_buddy"))
                    .filter(s -> s.getScoreValue() != null && !s.getScoreValue().isEmpty())
                    .collect(Collectors.toList());

            Set<String> eigenBlockKeys = eigenScoresOpDag.stream().map(Score::getBlockKey).collect(Collectors.toSet());

            List<BuddyScore> alleBuddyScoresOpDag = new ArrayList<>();
            alleBuddyScoresOpDag.addAll(alsUser2.stream().filter(bs -> bs.getDate().equals(buddyDag)).collect(Collectors.toList()));
            alleBuddyScoresOpDag.addAll(alsUser3.stream().filter(bs -> bs.getDate().equals(buddyDag)).collect(Collectors.toList()));
            alleBuddyScoresOpDag.addAll(alsUser4.stream().filter(bs -> bs.getDate().equals(buddyDag)).collect(Collectors.toList()));

            long buddyBlokjes = 0;
            for (BuddyScore bs : alleBuddyScoresOpDag) {
                if (!eigenBlockKeys.contains(bs.getBlockKey())) buddyBlokjes++;
            }
            punten += buddyBlokjes;

            try {
                Optional<TrainingsPlan> planOpt = trainingsplanRepository.findByDate(buddyDag);
                if (planOpt.isPresent()) {
                    int totaalBlokjes  = telTotaalBlokjes(planOpt.get());
                    long totaalIngevuld = eigenScoresOpDag.size() + buddyBlokjes;
                    if (totaalBlokjes >= 3 && totaalIngevuld >= totaalBlokjes) punten += 5;
                }
            } catch (Exception e) { /* Stil falen */ }
        }

        // ─── Event punten ─────────────────────────────
        if (periode == null) {
            // Totaal — alle events meetellen
            punten += telEventPunten(user, null);
        } else {
            // Maandelijks — alleen events waarvan ranking deze maand is ingevuld
            punten += telEventPunten(user, periode);
        }

        return punten;
    }

    // ─── Event punten berekenen ───────────────────────
    private int telEventPunten(User user, LocalDate[] periode) {
        int punten = 0;

        List<EventRegistratie> alsCapt = registratieRepository.findByCaptainEmail(user.getEmail());
        List<EventRegistratie> alsLid2 = registratieRepository.findByLid2Email(user.getEmail());
        List<EventRegistratie> alsLid3 = registratieRepository.findByLid3Email(user.getEmail());
        List<EventRegistratie> alsLid4 = registratieRepository.findByLid4Email(user.getEmail());

        List<EventRegistratie> alleRegistraties = new ArrayList<>();
        alleRegistraties.addAll(alsCapt);
        alleRegistraties.addAll(alsLid2);
        alleRegistraties.addAll(alsLid3);
        alleRegistraties.addAll(alsLid4);

        // Verwijder duplicaten (iemand kan zowel captain als lid zijn in edge cases)
        Set<Long> gezien = new HashSet<>();

        for (EventRegistratie reg : alleRegistraties) {
            if (!gezien.add(reg.getId())) continue;
            if (!reg.isRankingIngevuld()) continue;

            if (periode != null) {
                // Filter op rankingIngevuldOp binnen de periode
                if (reg.getRankingIngevuldOp() == null) continue;
                LocalDate datumIngevuld = reg.getRankingIngevuldOp().toLocalDate();
                if (datumIngevuld.isBefore(periode[0]) || datumIngevuld.isAfter(periode[1])) continue;
            }

            punten += 25;
        }

        return punten;
    }

    // ─── Tel totaal blokjes van een dag ───────────────
    @SuppressWarnings("unchecked")
    private int telTotaalBlokjes(TrainingsPlan plan) {
        int totaal = 0;
        if (plan.getWarmup()  != null && !plan.getWarmup().isBlank())  totaal++;
        if (plan.getCooling() != null && !plan.getCooling().isBlank()) totaal++;
        try {
            if (plan.getBlocksJson() != null) {
                List<Map<String, Object>> blocks = objectMapper.readValue(
                        plan.getBlocksJson(),
                        objectMapper.getTypeFactory().constructCollectionType(List.class, Map.class));
                totaal += blocks.size();
            }
        } catch (Exception e) { /* Stil falen */ }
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

    public static String[] getLevelNamen()    { return LEVEL_NAMEN; }
    public static int[]    getLevelDrempels() { return LEVEL_DREMPELS; }
}