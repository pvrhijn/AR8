package com.laverman.STM1D.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "buddy_scores")
public class BuddyScore {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate date;
    private String blockKey;
    private boolean scaled = false;

    // Gebruiker 1 — altijd een app gebruiker
    private String user1Email;
    private String user1Naam;
    private String user1Score;

    // Gebruiker 2 — kan app gebruiker of externe buddy zijn
    private String user2Email;  // null als externe buddy
    private String user2Naam;
    private String user2Score;

    // Gecombineerde score voor leaderboard sortering
    private String combinedScore;

    // Scoretype voor weergave
    private String scoreType;
}