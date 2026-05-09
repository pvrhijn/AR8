package com.laverman.STM1D.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "atleet_aanmeldingen")
public class AtleetAanmelding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 🧍 Wie ben jij
    private String naam;
    private String leeftijd;
    private String locatie;

    @Column(columnDefinition = "TEXT")
    private String sportachtergrond;

    // 💪 De atleet
    @Column(columnDefinition = "TEXT")
    private String favorieteMovement;

    @Column(columnDefinition = "TEXT")
    private String minsteMovement;

    @Column(columnDefinition = "TEXT")
    private String wedstrijdervaring;

    @Column(columnDefinition = "TEXT")
    private String doel;

    @Column(columnDefinition = "TEXT")
    private String motivatie;

    // 📸 Aanleveren
    private String instagram;
    private String fotoUrl;
    private String fotoPublicId;

    // Gekoppeld aan ingelogde gebruiker
    private String userEmail;

    private LocalDateTime aangemeldOp = LocalDateTime.now();
    private boolean goedgekeurd = false;
    private boolean afgewezen   = false; // aanpassing vereist
    private boolean uitgeschreven = false;
}