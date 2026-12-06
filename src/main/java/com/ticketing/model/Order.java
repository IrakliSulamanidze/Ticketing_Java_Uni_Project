package com.ticketing.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// ORDER is a word in SQL, so the table needs another name
@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String code;

    @ManyToOne(optional = false)
    private Customer customer;

    @ManyToOne(optional = false)
    private Event event;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total = BigDecimal.ZERO;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL)
    private List<Ticket> tickets = new ArrayList<>();

    protected Order() {
    }

    public Order(String code, Customer customer, Event event) {
        this.code = code;
        this.customer = customer;
        this.event = event;
    }

    public void addTicket(Ticket ticket) {
        tickets.add(ticket);
        total = total.add(ticket.getPrice());
    }

    public String getCode() {
        return code;
    }

    public Customer getCustomer() {
        return customer;
    }

    public Event getEvent() {
        return event;
    }

    public BigDecimal getTotal() {
        return total;
    }

    // read only, tickets are added with addTicket()
    public List<Ticket> getTickets() {
        return Collections.unmodifiableList(tickets);
    }
}
