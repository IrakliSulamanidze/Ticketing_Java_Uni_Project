package com.ticketing.controller;

import com.ticketing.dto.TicketResponse;
import com.ticketing.model.Ticket;
import com.ticketing.model.User;
import com.ticketing.service.TicketService;
import com.ticketing.service.UserService;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
@RequestMapping("/api/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final UserService userService;

    public TicketController(TicketService ticketService, UserService userService) {
        this.ticketService = ticketService;
        this.userService = userService;
    }

    @PostMapping("/{id}/cancel")
    public TicketResponse cancel(@PathVariable Long id, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        Ticket ticket = ticketService.cancelTicket(user, id);
        return TicketResponse.from(ticket);
    }
}
