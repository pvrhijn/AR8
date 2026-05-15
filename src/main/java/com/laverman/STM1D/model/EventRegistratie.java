package com.laverman.STM1D.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "event_registraties")
public class EventRegistratie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "event_id")
    private Event event;

    // Type: individueel / buddy / team
    private String type;

    // Team/buddy naam — bij individueel gewoon eigen naam
    private String naam;

    // Divisie — vrij tekstveld
    private String divisie;

    // Captain — persoon 1
    private String captainEmail;
    private String captainNaam;
    private String captainFotoUrl;
    private String captainFotoPublicId;

    // Lid 2
    private String lid2Email;
    private String lid2Naam;
    private String lid2FotoUrl;
    private String lid2FotoPublicId;

    // Lid 3
    private String lid3Email;
    private String lid3Naam;
    private String lid3FotoUrl;
    private String lid3FotoPublicId;

    // Lid 4
    private String lid4Email;
    private String lid4Naam;
    private String lid4FotoUrl;
    private String lid4FotoPublicId;

    // Eindranking
    private String eindranking;
    private boolean rankingIngevuld = false;

    private LocalDateTime aangemeldOp = LocalDateTime.now();
}