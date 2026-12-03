package com.ticketing.model;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("CUSTOMER")
public class Customer extends User {

    protected Customer() {
    }

    public Customer(String name, String email, String password) {
        super(name, email, password);
    }

    @Override
    public Role getRole() {
        return Role.CUSTOMER;
    }
}
