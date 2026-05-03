package com.laverman.STM1D.repository;

import com.laverman.STM1D.model.Note;
import com.laverman.STM1D.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface NoteRepository extends JpaRepository<Note, Long> {
    Optional<Note> findByUserAndDate(User user, LocalDate date);
    List<Note> findByUser(User user);
}