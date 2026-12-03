package com.ticketing.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

// only organizers get paid, so only they have an iban
@Entity
@DiscriminatorValue("ORGANIZER")
public class Organizer extends User {

    private String iban;

    protected Organizer() {
    }

    public Organizer(String name, String email, String password, String iban) {
        super(name, email, password);
        this.iban = iban;
    }

    public String getIban() {
        return iban;
    }

    @Override
    public Role getRole() {
        return Role.ORGANIZER;
    }
}
