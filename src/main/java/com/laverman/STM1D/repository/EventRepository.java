package com.laverman.STM1D.repository;

import com.laverman.STM1D.model.Event;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    // Alle events gesorteerd op vroegste datum
    @Query("SELECT e FROM Event e ORDER BY (SELECT MIN(d) FROM e.datums d) ASC")
    List<Event> findAllOrderByEarliestDate();
}