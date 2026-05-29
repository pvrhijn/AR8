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

    private String type;
    private String naam;
    private String divisie;

    // Captain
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

    // Groepsfoto — optioneel bij buddy/team
    private boolean groepsFoto = false;
    private String groepsFotoUrl;
    private String groepsFotoPublicId;

    private String eindranking;
    private boolean rankingIngevuld = false;

    private LocalDateTime aangemeldOp = LocalDateTime.now();
    private LocalDateTime rankingIngevuldOp;
}