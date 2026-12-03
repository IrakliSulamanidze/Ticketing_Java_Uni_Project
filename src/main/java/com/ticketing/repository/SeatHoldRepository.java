package com.ticketing.repository;

import com.ticketing.model.Customer;
import com.ticketing.model.Seat;
import com.ticketing.model.SeatHold;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SeatHoldRepository extends JpaRepository<SeatHold, Long> {

    Optional<SeatHold> findBySeatAndActiveTrue(Seat seat);

    List<SeatHold> findByCustomerAndActiveTrue(Customer customer);

    List<SeatHold> findByActiveTrueAndExpiresAtBefore(LocalDateTime time);
}
