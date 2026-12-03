package com.ticketing.repository;

import com.ticketing.model.Event;
import com.ticketing.model.MoneyTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MoneyTransactionRepository extends JpaRepository<MoneyTransaction, Long> {

    List<MoneyTransaction> findByEvent(Event event);
}
