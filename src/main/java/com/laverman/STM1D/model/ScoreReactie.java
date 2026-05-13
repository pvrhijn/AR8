package com.laverman.STM1D.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "score_reacties")
public class ScoreReactie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDate date;
    private String blockKey;
    private String doelEmail;   // op wiens score wordt gereageerd
    private String reactorEmail; // wie reageert
    private String emoji;        // 🔥 💪 👏 🎉 🦄
}