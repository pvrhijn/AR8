package com.laverman.STM1D.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "events")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String naam;

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "event_datums",
            joinColumns = @JoinColumn(name = "event_id"))
    @Column(name = "datum")
    private List<LocalDate> datums;

    private String locatie;

    @Column(columnDefinition = "TEXT")
    private String beschrijving;

    private String fotoUrl;
    private String fotoPublicId;
}