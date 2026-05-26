package com.session11_bai3.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ShoppingCart {
    private Long id;
    private Long userId;
    private List<CartItem> items = new ArrayList<>();

    public ShoppingCart(Long id, Long userId) {
        this.id = id;
        this.userId = userId;
        this.items = new ArrayList<>();
    }

    public double getTotalPrice() {
        return items.stream()
                .mapToDouble(item -> item.getPrice() * item.getQuantity())
                .sum();
    }
}
