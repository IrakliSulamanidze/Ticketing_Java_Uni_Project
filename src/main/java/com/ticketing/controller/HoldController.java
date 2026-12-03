package com.ticketing.controller;

import com.ticketing.dto.HoldRequest;
import com.ticketing.dto.HoldResponse;
import com.ticketing.model.SeatHold;
import com.ticketing.model.User;
import com.ticketing.service.SeatHoldService;
import com.ticketing.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/holds")
public class HoldController {

    private final SeatHoldService seatHoldService;
    private final UserService userService;

    public HoldController(SeatHoldService seatHoldService, UserService userService) {
        this.seatHoldService = seatHoldService;
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<HoldResponse> hold(@Valid @RequestBody HoldRequest request, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        List<HoldResponse> result = new ArrayList<>();
        for (SeatHold hold : seatHoldService.holdSeats(user, request.eventId(), request.seatIds())) {
            result.add(HoldResponse.from(hold));
        }
        return result;
    }

    @GetMapping
    public List<HoldResponse> myHolds(Principal principal) {
        User user = userService.getByEmail(principal.getName());
        List<HoldResponse> result = new ArrayList<>();
        for (SeatHold hold : seatHoldService.myHolds(user)) {
            result.add(HoldResponse.from(hold));
        }
        return result;
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void release(@PathVariable Long id, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        seatHoldService.releaseHold(user, id);
    }
}
