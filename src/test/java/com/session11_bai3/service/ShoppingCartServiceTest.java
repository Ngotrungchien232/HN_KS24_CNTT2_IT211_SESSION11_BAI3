package com.session11_bai3.service;

import com.session11_bai3.exception.InsufficientStockException;
import com.session11_bai3.exception.InvalidQuantityException;
import com.session11_bai3.exception.ProductNotFoundException;
import com.session11_bai3.model.CartItem;
import com.session11_bai3.model.Product;
import com.session11_bai3.model.ShoppingCart;
import com.session11_bai3.repository.CartRepository;
import com.session11_bai3.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingCartServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CartRepository cartRepository;

    @InjectMocks
    private ShoppingCartService shoppingCartService;

    private Product product;
    private ShoppingCart cart;
    private final Long USER_ID = 1L;
    private final Long PRODUCT_ID = 100L;

    @BeforeEach
    void setUp() {
        product = new Product(PRODUCT_ID, "Ao thun", 150000.0, 10);

        List<CartItem> items = new ArrayList<>();
        cart = new ShoppingCart(1L, USER_ID, items);
    }

    // ===================== addProductToCart =====================

    @Test
    @DisplayName("TC01 - Them san pham moi vao gio thanh cong")
    void addProductToCart_Success_NewProduct() {
        // Chuan bi: gio hang da ton tai nhung chua co san pham nay
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        ShoppingCart result = shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 3);

        // Kiem tra ket qua
        assertNotNull(result);

        // Dung ArgumentCaptor de kiem tra du lieu duoc luu co chinh xac khong
        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());

        ShoppingCart savedCart = captor.getValue();
        assertEquals(1, savedCart.getItems().size());
        assertEquals(PRODUCT_ID, savedCart.getItems().get(0).getProductId());
        assertEquals(3, savedCart.getItems().get(0).getQuantity());
        assertEquals(150000.0, savedCart.getItems().get(0).getPrice());
    }

    @Test
    @DisplayName("TC02 - Them san pham da co trong gio -> cong them so luong")
    void addProductToCart_Success_ExistingProduct_IncreasesQuantity() {
        // San pham da co trong gio voi so luong 2
        CartItem existingItem = new CartItem(PRODUCT_ID, 2, 150000.0);
        cart.getItems().add(existingItem);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 3);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());

        // So luong phai la 2 + 3 = 5
        CartItem item = captor.getValue().getItems().get(0);
        assertEquals(5, item.getQuantity());
    }

    @Test
    @DisplayName("TC03 - Them san pham khi chua co gio hang -> tu dong tao gio moi")
    void addProductToCart_Success_CartNotExist_CreateNewCart() {
        // cartRepository tra ve empty -> service phai tu tao gio moi
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.empty());
        when(cartRepository.save(any(ShoppingCart.class))).thenAnswer(inv -> inv.getArgument(0));

        ShoppingCart result = shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 2);

        assertNotNull(result);
        assertEquals(USER_ID, result.getUserId());
        assertEquals(1, result.getItems().size());
        verify(cartRepository).save(any(ShoppingCart.class));
    }

    @Test
    @DisplayName("TC04 - Them san pham voi so luong = 0 -> nem InvalidQuantityException")
    void addProductToCart_Fail_InvalidQuantity_Zero() {
        // Khong can mock vi exception nem truoc khi goi repository
        assertThrows(InvalidQuantityException.class,
                () -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 0));

        // Dam bao khong goi gi den repository
        verifyNoInteractions(productRepository);
        verifyNoInteractions(cartRepository);
    }

    @Test
    @DisplayName("TC05 - Them san pham voi so luong am -> nem InvalidQuantityException")
    void addProductToCart_Fail_InvalidQuantity_Negative() {
        assertThrows(InvalidQuantityException.class,
                () -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, -5));

        verifyNoInteractions(productRepository);
        verifyNoInteractions(cartRepository);
    }

    @Test
    @DisplayName("TC06 - Them san pham khong ton tai trong he thong -> nem ProductNotFoundException")
    void addProductToCart_Fail_ProductNotFound() {
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 2));

        verify(productRepository).findById(PRODUCT_ID);
        verifyNoInteractions(cartRepository);
    }

    @Test
    @DisplayName("TC07 - Them san pham vuot qua ton kho -> nem InsufficientStockException")
    void addProductToCart_Fail_InsufficientStock() {
        // Ton kho chi con 10 nhung user them 15
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));

        assertThrows(InsufficientStockException.class,
                () -> shoppingCartService.addProductToCart(USER_ID, PRODUCT_ID, 15));

        verifyNoInteractions(cartRepository);
    }

    // ===================== updateProductQuantity =====================

    @Test
    @DisplayName("TC08 - Cap nhat so luong thanh cong va dung gia hien hanh")
    void updateProductQuantity_Success() {
        // Gio co san pham voi gia cu 100000
        CartItem item = new CartItem(PRODUCT_ID, 2, 100000.0);
        cart.getItems().add(item);

        // Gia san pham da thay doi len 150000
        product.setPrice(150000.0);

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 5);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());

        CartItem updatedItem = captor.getValue().getItems().get(0);
        assertEquals(5, updatedItem.getQuantity());
        // Gia phai duoc cap nhat theo gia hien hanh
        assertEquals(150000.0, updatedItem.getPrice());
    }

    @Test
    @DisplayName("TC09 - Cap nhat so luong vuot ton kho moi sau khi user khac mua -> nem InsufficientStockException")
    void updateProductQuantity_Fail_StockReducedByAnotherUser() {
        /*
         * Kich ban: User A them 5 san pham X vao gio.
         * User B mua het 8 san pham X -> ton kho giam xuong con 2.
         * User A co gat cap nhat len 7 -> ton kho khong du -> phai nem exception.
         */
        product.setStock(2); // ton kho chi con 2 sau khi user B mua

        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.of(product));
        // Khong can stub cartRepository vi exception duoc nem truoc khi goi cartRepository

        assertThrows(InsufficientStockException.class,
                () -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 7));

        // Dam bao khong save gio hang sai
        verify(cartRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC10 - Cap nhat so luong = 0 -> nem InvalidQuantityException")
    void updateProductQuantity_Fail_QuantityZero() {
        assertThrows(InvalidQuantityException.class,
                () -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 0));

        verifyNoInteractions(productRepository);
        verifyNoInteractions(cartRepository);
    }

    @Test
    @DisplayName("TC11 - Cap nhat san pham da bi xoa khoi he thong -> nem ProductNotFoundException")
    void updateProductQuantity_Fail_ProductDeleted() {
        // productRepository tra ve empty vi san pham da bi xoa
        when(productRepository.findById(PRODUCT_ID)).thenReturn(Optional.empty());

        assertThrows(ProductNotFoundException.class,
                () -> shoppingCartService.updateProductQuantity(USER_ID, PRODUCT_ID, 3));

        verify(productRepository).findById(PRODUCT_ID);
        verify(cartRepository, never()).save(any());
    }

    // ===================== removeProductFromCart =====================

    @Test
    @DisplayName("TC12 - Xoa san pham khoi gio hang thanh cong")
    void removeProductFromCart_Success() {
        CartItem item = new CartItem(PRODUCT_ID, 2, 150000.0);
        cart.getItems().add(item);

        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID);

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());

        // Gio phai trong sau khi xoa
        assertTrue(captor.getValue().getItems().isEmpty());
    }

    @Test
    @DisplayName("TC13 - Xoa san pham da bi xoa khoi he thong nhung van con trong gio -> cho phep xoa gio")
    void removeProductFromCart_Success_ProductDeletedFromSystem_ButStillInCart() {
        // San pham da bi xoa khoi he thong (productRepository tra ve empty)
        // nhung item van ton tai trong gio hang cua user
        CartItem item = new CartItem(PRODUCT_ID, 1, 150000.0);
        cart.getItems().add(item);

        // Khong mock productRepository vi removeProductFromCart khong can kiem tra product
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));
        when(cartRepository.save(any(ShoppingCart.class))).thenReturn(cart);

        // Phai xoa duoc, khong nem exception
        assertDoesNotThrow(() -> shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID));

        ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
        verify(cartRepository).save(captor.capture());
        assertTrue(captor.getValue().getItems().isEmpty());
    }

    @Test
    @DisplayName("TC14 - Xoa san pham khong co trong gio -> nem RuntimeException")
    void removeProductFromCart_Fail_ProductNotInCart() {
        // Gio trong, san pham khong ton tai trong gio
        when(cartRepository.findByUserId(USER_ID)).thenReturn(Optional.of(cart));

        assertThrows(RuntimeException.class,
                () -> shoppingCartService.removeProductFromCart(USER_ID, PRODUCT_ID));

        verify(cartRepository, never()).save(any());
    }
}
