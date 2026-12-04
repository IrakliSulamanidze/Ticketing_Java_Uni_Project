package com.ticketing.repository;

import com.ticketing.model.Event;
import com.ticketing.model.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface EventRepository extends JpaRepository<Event, Long> {

    List<Event> findAllByOrderByStartsAtAsc();

    List<Event> findByStatusAndReminderSentFalseAndStartsAtBetween(EventStatus status, LocalDateTime from, LocalDateTime to);
}
