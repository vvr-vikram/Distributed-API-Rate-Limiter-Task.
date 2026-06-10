package com.bharat.ratelimiter.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Product Catalog API", description = "Endpoints for viewing Indian products (Rate limited & Secured)")
@SecurityRequirement(name = "ApiKey")
public class ProductController {

   
    public record Product(int id, String name, String category, String price, String description) {}

    private final List<Product> products = Arrays.asList(
            new Product(1, "Amul Pure Ghee", "Dairy", "₹650 per Litre", "Pure cow ghee from India's favorite dairy brand."),
            new Product(2, "Darjeeling First Flush Tea", "Beverages", "₹1200 per 250g", "Exquisite organic black tea from the hills of Darjeeling."),
            new Product(3, "Kanchipuram Silk Saree", "Apparel", "₹8500", "Handwoven traditional pure silk saree from Tamil Nadu."),
            new Product(4, "Alphonso Mangoes (Hapus)", "Fruits", "₹900 per Dozen", "King of mangoes sourced directly from Devgad, Maharashtra."),
            new Product(5, "Kashmiri Organic Saffron", "Spices", "₹350 per Gram", "Premium Grade-A saffron handpicked from the fields of Pampore.")
    );

    @GetMapping
    @Operation(summary = "Get all Indian products", description = "Retrieves a list of available premium Indian products. Rate limited.")
    public ResponseEntity<List<Product>> getProducts() {
        return ResponseEntity.ok(products);
    }
}
