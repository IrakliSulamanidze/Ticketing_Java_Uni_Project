package com.ticketing.controller;

import com.ticketing.dto.BuyerResponse;
import com.ticketing.dto.EventRequest;
import com.ticketing.dto.EventResponse;
import com.ticketing.dto.PricesRequest;
import com.ticketing.dto.SeatResponse;
import com.ticketing.model.Event;
import com.ticketing.model.Seat;
import com.ticketing.model.User;
import com.ticketing.service.EventService;
import com.ticketing.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/events")
public class EventController {

    private final EventService eventService;
    private final UserService userService;

    public EventController(EventService eventService, UserService userService) {
        this.eventService = eventService;
        this.userService = userService;
    }

    @GetMapping
    public List<EventResponse> list() {
        List<EventResponse> result = new ArrayList<>();
        for (Event event : eventService.listEvents()) {
            result.add(EventResponse.from(event));
        }
        return result;
    }

    @GetMapping("/{id}/seats")
    public List<SeatResponse> seats(@PathVariable Long id) {
        List<SeatResponse> result = new ArrayList<>();
        for (Seat seat : eventService.getEvent(id).getSeats()) {
            result.add(SeatResponse.from(seat));
        }
        return result;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EventResponse create(@Valid @RequestBody EventRequest request, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return EventResponse.from(eventService.createEvent(user, request));
    }

    @PostMapping("/{id}/cancel")
    public EventResponse cancel(@PathVariable Long id, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return EventResponse.from(eventService.cancelEvent(user, id));
    }

    @PostMapping("/{id}/complete")
    public EventResponse complete(@PathVariable Long id, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return EventResponse.from(eventService.completeEvent(user, id));
    }

    @PutMapping("/{id}/prices")
    public EventResponse changePrices(@PathVariable Long id, @Valid @RequestBody PricesRequest request, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        Event event = eventService.changePrices(user, id, request.seatPrice(), request.standingPrice());
        return EventResponse.from(event);
    }

    @GetMapping("/{id}/buyers")
    public List<BuyerResponse> buyers(@PathVariable Long id, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return eventService.buyers(user, id);
    }
}
