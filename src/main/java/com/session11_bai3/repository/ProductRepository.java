package com.session11_bai3.repository;

import com.session11_bai3.model.Product;

import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(Long id);
}
