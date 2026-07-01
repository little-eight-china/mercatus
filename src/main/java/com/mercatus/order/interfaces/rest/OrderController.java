package com.mercatus.order.interfaces.rest;

import com.mercatus.order.application.dto.CreateOrderCommand;
import com.mercatus.order.application.dto.OrderRepresentation;
import com.mercatus.order.application.service.OrderApplicationService;
import com.mercatus.order.domain.valueobject.OrderId;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderApplicationService orderApplicationService;

    public OrderController(OrderApplicationService orderApplicationService) {
        this.orderApplicationService = orderApplicationService;
    }

    @PostMapping
    public ResponseEntity<OrderId> createOrder(@RequestBody CreateOrderCommand command) {
        OrderId orderId = orderApplicationService.createOrder(command);
        return ResponseEntity
            .created(URI.create("/api/orders/" + orderId.value()))
            .body(orderId);
    }

    @PutMapping("/{orderId}/pay")
    public ResponseEntity<Void> payOrder(@PathVariable String orderId) {
        orderApplicationService.payOrder(orderId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{orderId}/ship")
    public ResponseEntity<Void> shipOrder(@PathVariable String orderId) {
        orderApplicationService.shipOrder(orderId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{orderId}/deliver")
    public ResponseEntity<Void> deliverOrder(@PathVariable String orderId) {
        orderApplicationService.deliverOrder(orderId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{orderId}/cancel")
    public ResponseEntity<Void> cancelOrder(@PathVariable String orderId) {
        orderApplicationService.cancelOrder(orderId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{orderId}")
    public ResponseEntity<OrderRepresentation> getOrder(@PathVariable String orderId) {
        OrderRepresentation representation = orderApplicationService.getOrder(orderId);
        return ResponseEntity.ok(representation);
    }
}
