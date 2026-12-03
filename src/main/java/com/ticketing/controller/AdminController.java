package com.ticketing.controller;

import com.ticketing.model.AuditEntry;
import com.ticketing.model.User;
import com.ticketing.service.AuditService;
import com.ticketing.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AuditService auditService;
    private final UserService userService;

    public AdminController(AuditService auditService, UserService userService) {
        this.auditService = auditService;
        this.userService = userService;
    }

    @GetMapping("/audit")
    public List<AuditEntry> audit(Principal principal) {
        User user = userService.getByEmail(principal.getName());
        return auditService.findAll(user);
    }
}
