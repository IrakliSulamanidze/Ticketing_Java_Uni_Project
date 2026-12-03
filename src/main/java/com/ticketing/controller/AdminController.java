package com.ticketing.controller;

import com.ticketing.dto.PayoutRequest;
import com.ticketing.dto.PayoutResponse;
import com.ticketing.dto.SummaryResponse;
import com.ticketing.model.AuditEntry;
import com.ticketing.model.Payout;
import com.ticketing.model.User;
import com.ticketing.service.AuditService;
import com.ticketing.service.PayoutService;
import com.ticketing.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AuditService auditService;
    private final PayoutService payoutService;
    private final UserService userService;

    public AdminController(AuditService auditService, PayoutService payoutService, UserService userService) {
        this.auditService = auditService;
        this.payoutService = payoutService;
        this.userService = userService;
    }

    @GetMapping("/audit")
    public List<AuditEntry> audit(Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return auditService.findAll(user);
    }

    @GetMapping("/events/{id}/summary")
    public SummaryResponse summary(@PathVariable Long id, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return payoutService.summary(user, id);
    }

    @PostMapping("/payouts")
    @ResponseStatus(HttpStatus.CREATED)
    public PayoutResponse pay(@Valid @RequestBody PayoutRequest request, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        Payout payout = payoutService.payOrganizer(user, request.eventId(), request.type(), request.value());
        return PayoutResponse.from(payout);
    }
}
