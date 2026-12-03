package com.ticketing.repository;

import com.ticketing.model.Event;
import com.ticketing.model.Ticket;
import com.ticketing.model.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    List<Ticket> findByEventAndStatus(Event event, TicketStatus status);
}
