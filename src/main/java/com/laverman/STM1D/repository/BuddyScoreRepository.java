package com.laverman.STM1D.repository;

import com.laverman.STM1D.model.BuddyScore;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface BuddyScoreRepository extends JpaRepository<BuddyScore, Long> {

    // Alle buddy scores voor een blok op een dag
    List<BuddyScore> findByDateAndBlockKey(LocalDate date, String blockKey);

    // Buddy score van een specifieke gebruiker op een dag voor een blok
    Optional<BuddyScore> findByDateAndBlockKeyAndUser1Email(
            LocalDate date, String blockKey, String user1Email);

    Optional<BuddyScore> findByDateAndBlockKeyAndUser2Email(
            LocalDate date, String blockKey, String user2Email);

    // Alle buddy scores waarbij gebruiker captain is
    List<BuddyScore> findByUser1Email(String email);

    // Alle buddy scores waarbij gebruiker buddy is
    List<BuddyScore> findByUser2Email(String email);
    List<BuddyScore> findByUser3Email(String email);
    List<BuddyScore> findByUser4Email(String email);
}