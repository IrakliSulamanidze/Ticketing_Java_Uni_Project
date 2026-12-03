package com.ticketing.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;

@Entity
public class AuditEntry extends BaseEntity {

    @Column(nullable = false)
    private String actor;

    @Column(nullable = false)
    private String action;

    private String details;

    protected AuditEntry() {
    }

    public AuditEntry(String actor, String action, String details) {
        this.actor = actor;
        this.action = action;
        this.details = details;
    }

    public String getActor() {
        return actor;
    }

    public String getAction() {
        return action;
    }

    public String getDetails() {
        return details;
    }
}
