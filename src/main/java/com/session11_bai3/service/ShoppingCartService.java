package com.session11_bai3.service;

import com.session11_bai3.exception.InsufficientStockException;
import com.session11_bai3.exception.InvalidQuantityException;
import com.session11_bai3.exception.ProductNotFoundException;
import com.session11_bai3.model.CartItem;
import com.session11_bai3.model.Product;
import com.session11_bai3.model.ShoppingCart;
import com.session11_bai3.repository.CartRepository;
import com.session11_bai3.repository.ProductRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ShoppingCartService {

    private final ProductRepository productRepository;
    private final CartRepository cartRepository;

    public ShoppingCartService(ProductRepository productRepository, CartRepository cartRepository) {
        this.productRepository = productRepository;
        this.cartRepository = cartRepository;
    }

    // Them san pham vao gio hang
    public ShoppingCart addProductToCart(Long userId, Long productId, int quantity) {
        // Kiem tra so luong hop le
        if (quantity <= 0) {
            throw new InvalidQuantityException("So luong phai lon hon 0");
        }

        // Kiem tra san pham ton tai
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Khong tim thay san pham voi id: " + productId));

        // Kiem tra ton kho
        if (product.getStock() < quantity) {
            throw new InsufficientStockException("Ton kho khong du. Ton kho hien tai: " + product.getStock());
        }

        // Lay gio hang cua user, neu chua co thi tao moi
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElse(new ShoppingCart(null, userId));

        // Kiem tra xem san pham da co trong gio chua
        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            // Neu da co thi tang so luong va cap nhat gia theo gia hien hanh
            CartItem item = existingItem.get();
            int newQuantity = item.getQuantity() + quantity;
            if (product.getStock() < newQuantity) {
                throw new InsufficientStockException("Ton kho khong du. Ton kho hien tai: " + product.getStock());
            }
            item.setQuantity(newQuantity);
            item.setPrice(product.getPrice()); // luon dung gia hien hanh
        } else {
            // Neu chua co thi them moi vao gio
            CartItem newItem = new CartItem(productId, quantity, product.getPrice());
            cart.getItems().add(newItem);
        }

        return cartRepository.save(cart);
    }

    // Cap nhat so luong san pham trong gio hang
    public ShoppingCart updateProductQuantity(Long userId, Long productId, int newQuantity) {
        // Kiem tra so luong hop le
        if (newQuantity <= 0) {
            throw new InvalidQuantityException("So luong phai lon hon 0");
        }

        // Kiem tra san pham ton tai
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException("Khong tim thay san pham voi id: " + productId));

        // Kiem tra ton kho
        if (product.getStock() < newQuantity) {
            throw new InsufficientStockException("Ton kho khong du. Ton kho hien tai: " + product.getStock());
        }

        // Lay gio hang cua user
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Khong tim thay gio hang cua user: " + userId));

        // Tim san pham trong gio
        CartItem item = cart.getItems().stream()
                .filter(i -> i.getProductId().equals(productId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("San pham khong co trong gio hang"));

        // Cap nhat so luong va gia hien hanh
        item.setQuantity(newQuantity);
        item.setPrice(product.getPrice()); // luon dung gia hien hanh

        return cartRepository.save(cart);
    }

    // Xoa san pham khoi gio hang
    public ShoppingCart removeProductFromCart(Long userId, Long productId) {
        // Lay gio hang cua user
        ShoppingCart cart = cartRepository.findByUserId(userId)
                .orElseThrow(() -> new RuntimeException("Khong tim thay gio hang cua user: " + userId));

        // Neu san pham da bi xoa khoi he thong (productRepository tra ve empty)
        // van cho phep xoa khoi gio hang de dam bao gio hang sach
        boolean removed = cart.getItems().removeIf(item -> item.getProductId().equals(productId));

        if (!removed) {
            throw new RuntimeException("San pham khong co trong gio hang");
        }

        return cartRepository.save(cart);
    }
}
