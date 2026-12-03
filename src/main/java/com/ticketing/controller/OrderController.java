package com.ticketing.controller;

import com.ticketing.dto.OrderRequest;
import com.ticketing.dto.OrderResponse;
import com.ticketing.model.Order;
import com.ticketing.model.User;
import com.ticketing.service.OrderService;
import com.ticketing.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;

    public OrderController(OrderService orderService, UserService userService) {
        this.orderService = orderService;
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(@Valid @RequestBody OrderRequest request, Principal principal) {
        User user = userService.getByEmail(principal.getName());
        Order order = orderService.checkout(user, request.eventId(), request.standingCount());
        return OrderResponse.from(order);
    }

    @GetMapping
    public List<OrderResponse> myOrders(Principal principal) {
        User user = userService.getByEmail(principal.getName());
        List<OrderResponse> result = new ArrayList<>();
        for (Order order : orderService.myOrders(user)) {
            result.add(OrderResponse.from(order));
        }
        return result;
    }
}
