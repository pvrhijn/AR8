package com.laverman.STM1D.repository;

import com.laverman.STM1D.model.ScoreReactie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ScoreReactieRepository extends JpaRepository<ScoreReactie, Long> {

    // Alle reacties voor een blok op een dag
    List<ScoreReactie> findByDateAndBlockKey(LocalDate date, String blockKey);

    // Specifieke reactie van een gebruiker op een score
    Optional<ScoreReactie> findByDateAndBlockKeyAndDoelEmailAndReactorEmailAndEmoji(
            LocalDate date, String blockKey,
            String doelEmail, String reactorEmail, String emoji);

    // Alle reacties van een reactor op een blok
    List<ScoreReactie> findByDateAndBlockKeyAndReactorEmail(
            LocalDate date, String blockKey, String reactorEmail);
}