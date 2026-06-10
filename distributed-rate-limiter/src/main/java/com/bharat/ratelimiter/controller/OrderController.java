package com.bharat.ratelimiter.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/orders")
@Tag(name = "Order Processing API", description = "Endpoints for placing orders (Strictly Rate limited & Secured)")
@SecurityRequirement(name = "ApiKey")
public class OrderController {

    public record OrderRequest(
            @NotBlank(message = "Product name cannot be blank")
            String productName,
            
            @Min(value = 1, message = "Quantity must be at least 1")
            int quantity,
            
            @NotBlank(message = "Customer name cannot be blank")
            String customerName,
            
            @NotBlank(message = "Delivery city cannot be blank")
            String deliveryCity
    ) {}

    public record OrderResponse(
            String orderId,
            String productName,
            int quantity,
            String customerName,
            String deliveryCity,
            String status,
            String deliveryPartner,
            String estimatedDelivery
    ) {}

    @PostMapping
    @Operation(summary = "Place a new order", description = "Submits an order for processing. This has strict rate limits to prevent double-booking or spam.")
    public ResponseEntity<OrderResponse> placeOrder(@Valid @RequestBody OrderRequest request) {
        String orderId = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        
        // Define Indian delivery partner and estimation
        String deliveryPartner = "India Post Speed Post";
        if (request.deliveryCity().equalsIgnoreCase("Mumbai") || 
            request.deliveryCity().equalsIgnoreCase("Delhi") || 
            request.deliveryCity().equalsIgnoreCase("Bengaluru") ||
            request.deliveryCity().equalsIgnoreCase("Chennai")) {
            deliveryPartner = "Delhivery Express";
        }

        OrderResponse response = new OrderResponse(
                orderId,
                request.productName(),
                request.quantity(),
                request.customerName(),
                request.deliveryCity(),
                "SUCCESSFULLY_PLACED",
                deliveryPartner,
                "Estimated delivery in 2-3 business days."
        );

        return ResponseEntity.ok(response);
    }
}
