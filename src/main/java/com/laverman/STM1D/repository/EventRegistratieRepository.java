package com.laverman.STM1D.repository;

import com.laverman.STM1D.model.Event;
import com.laverman.STM1D.model.EventRegistratie;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventRegistratieRepository extends JpaRepository<EventRegistratie, Long> {

    // Alle registraties voor een event
    List<EventRegistratie> findByEvent(Event event);

    // Alle registraties per type voor een event
    List<EventRegistratie> findByEventAndType(Event event, String type);

    // Check of captain al geregistreerd is voor dit event
    Optional<EventRegistratie> findByEventAndCaptainEmail(Event event, String captainEmail);

    // Alle registraties van een captain
    List<EventRegistratie> findByCaptainEmail(String captainEmail);

    // Registraties waarbij iemand lid is
    List<EventRegistratie> findByLid2Email(String email);
    List<EventRegistratie> findByLid3Email(String email);
    List<EventRegistratie> findByLid4Email(String email);
}