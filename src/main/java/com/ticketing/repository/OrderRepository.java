package com.ticketing.repository;

import com.ticketing.model.Customer;
import com.ticketing.model.Order;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {

    List<Order> findByCustomerOrderByIdDesc(Customer customer);
}
