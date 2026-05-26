# Bai tap 3 - Kiem thu gio hang (ShoppingCart)

---

## Phan 1 - Phan tich logic

### Kich ban phuc tap: Race Condition khi nhieu nguoi dung cung mua

**Mo ta kich ban:**

1. He thong co san pham X (Ao thun), ton kho hien tai = 10 san pham.
2. **Nguoi dung A** them san pham X vao gio hang voi so luong 5. He thong kiem tra ton kho (10 >= 5), hop le, them vao gio thanh cong.
3. **Nguoi dung B** cung luc do mua 8 san pham X va thanh toan thanh cong. Ton kho giam xuong con 2 san pham.
4. **Nguoi dung A** quay lai gio hang, muon tang so luong san pham X tu 5 len 7 va goi `updateProductQuantity(userId, productId, 7)`.

**Ket qua mong doi:** He thong phai nem `InsufficientStockException` vi ton kho hien tai chi con 2 ma nguoi dung A muon cap nhat len 7.

---

### Phan tich cac diem tiem an gay loi

#### Loi 1: Khong kiem tra lai ton kho khi cap nhat so luong

Neu `ShoppingCartService.updateProductQuantity` khong goi `productRepository.findById` de lay ton kho moi nhat ma chi dung thong tin da cache truoc do, he thong se hieu ton kho van con 10 va chap nhan yeu cau cap nhat len 7.

**Hau qua:**
- Gio hang cua nguoi dung A cho phep so luong 7 trong khi thuc te chi con 2 san pham.
- Khi thanh toan, he thong moi phat hien khong du hang, dan den loi muon va trai nghiem nguoi dung kem.
- Co the gay tinh trang ban hang qua so luong ton kho (overselling).

#### Loi 2: Khong kiem tra lai ton kho khi cong don so luong (addProductToCart)

Neu nguoi dung A da co 5 san pham X trong gio va them 3 san pham nua, nhung service chi kiem tra `stock >= 3` thay vi kiem tra `stock >= (5 + 3) = 8`, he thong van chap nhan trong khi thuc te ton kho khong du.

**Hau qua:** Tong so luong trong gio vuot ton kho, gây loi khi thanh toan.

#### Loi 3: Gia san pham khong duoc cap nhat theo gia hien hanh

Neu service giu nguyen gia san pham tai thoi diem them vao gio (100,000 VND) thay vi lay gia hien hanh khi cap nhat (co the da tang len 150,000 VND), nguoi dung se thanh toan sai gia.

**Hau qua:** That thoat doanh thu hoac gay buc xuc cho khach hang.

#### Loi 4: San pham bi xoa khoi he thong nhung van con trong gio hang

Neu admin xoa san pham X khoi he thong, nhung nguoi dung A van co san pham X trong gio hang cua minh. Khi nguoi dung A goi `updateProductQuantity`, service goi `productRepository.findById` va nhan `Optional.empty()`. Neu service khong xu ly truong hop nay, se nem `NullPointerException` hoac loi khong ro rang thay vi thong bao lich su rang san pham da khong con.

**Hau qua:** Ung dung bi crash hoac nguoi dung thay thong bao loi kho hieu.

#### Loi 5: Khong tu dong tao gio hang moi cho nguoi dung lan dau mua

Neu `cartRepository.findByUserId` tra ve `Optional.empty()` ma service nem exception thay vi tu dong tao gio hang moi, nguoi dung moi se khong the them san pham vao gio.

**Hau qua:** Nguoi dung moi khong the mua hang, mat doanh thu ngay tu buoc dau tien.

---

### Tom tat nguyen tac thiet ke de tranh loi

| Nguyen tac | Xu ly dung |
|---|---|
| Luon lay ton kho moi nhat | Goi `productRepository.findById` truoc moi thao tac them/cap nhat |
| Kiem tra tong so luong khi cong don | `newQuantity = current + adding`, kiem tra `stock >= newQuantity` |
| Dung gia hien hanh | Goi `product.getPrice()` moi lan, khong cache gia cu |
| Xu ly san pham bi xoa | Cho phep xoa khoi gio, nem exception ro rang khi cap nhat |
| Tu dong tao gio moi | Neu `findByUserId` tra ve empty, tao `new ShoppingCart` thay vi nem exception |

---

## Phan 2 - Mo ta cac test cases

File test: `src/test/java/com/session11_bai3/service/ShoppingCartServiceTest.java`

Su dung **JUnit 5** va **Mockito** de kiem thu `ShoppingCartService` voi 14 test cases.

### Cong cu su dung

- `@ExtendWith(MockitoExtension.class)`: Kich hoat Mockito trong JUnit 5.
- `@Mock`: Tao mock object cho `ProductRepository` va `CartRepository`.
- `@InjectMocks`: Tao `ShoppingCartService` va tu dong inject cac mock vao.
- `when().thenReturn()`: Gia lap hanh vi cua dependency theo tung kich ban.
- `verify()`: Xac nhan phuong thuc duoc goi dung so lan va dung tham so.
- `ArgumentCaptor`: Bat doi tuong `ShoppingCart` truoc khi luu vao repository de kiem tra gia tri chinh xac.

---

### Nhom 1: addProductToCart

| Ma TC | Ten kich ban | Loai | Ket qua mong doi |
|---|---|---|---|
| TC01 | Them san pham moi vao gio thanh cong | Happy Path | Item moi duoc them, so luong = 3, gia = 150000 |
| TC02 | Them san pham da co trong gio (cong them so luong) | Happy Path | So luong tu 2 tang len 5 (2 + 3) |
| TC03 | Gio hang chua ton tai, tu dong tao gio moi | Happy Path | Gio moi duoc tao, userId dung, co 1 item |
| TC04 | So luong them = 0 | Unhappy Path | Nem `InvalidQuantityException`, khong goi repository |
| TC05 | So luong them am (-5) | Unhappy Path | Nem `InvalidQuantityException`, khong goi repository |
| TC06 | San pham khong ton tai trong he thong | Unhappy Path | Nem `ProductNotFoundException`, khong goi cartRepository |
| TC07 | So luong them (15) vuot qua ton kho (10) | Unhappy Path | Nem `InsufficientStockException`, khong goi cartRepository |

**Mo ta ki thuat TC03 (tu dong tao gio moi):**

```
cartRepository.findByUserId(userId) tra ve Optional.empty()
-> Service tao new ShoppingCart(null, userId)
-> Them item vao gio moi
-> Goi cartRepository.save(gioMoi)
```

---

### Nhom 2: updateProductQuantity

| Ma TC | Ten kich ban | Loai | Ket qua mong doi |
|---|---|---|---|
| TC08 | Cap nhat so luong va dung gia hien hanh | Happy Path | So luong = 5, gia cap nhat tu 100000 len 150000 |
| TC09 | Ton kho giam do user khac mua, cap nhat vuot ton kho moi | Phuc tap | Nem `InsufficientStockException`, khong save |
| TC10 | So luong cap nhat = 0 | Unhappy Path | Nem `InvalidQuantityException`, khong goi repository |
| TC11 | San pham da bi xoa khoi he thong | Unhappy Path | Nem `ProductNotFoundException`, khong save |

**Mo ta ki thuat TC09 (kich ban race condition):**

```
Ton kho ban dau = 10
User B mua 8 san pham -> ton kho con 2
productRepository.findById tra ve product voi stock = 2
User A goi updateProductQuantity(userId, productId, 7)
Service kiem tra: 2 < 7 -> nem InsufficientStockException
cartRepository.save KHONG duoc goi
```

Day la kich ban quan trong nhat trong bai, mo phong tinh huong thuc te khi nhieu nguoi dung cung tac dong den cung mot san pham.

---

### Nhom 3: removeProductFromCart

| Ma TC | Ten kich ban | Loai | Ket qua mong doi |
|---|---|---|---|
| TC12 | Xoa san pham khoi gio thanh cong | Happy Path | Gio rong sau khi xoa, cartRepository.save duoc goi |
| TC13 | San pham bi xoa khoi he thong nhung van con trong gio | Phuc tap | Cho phep xoa khoi gio, khong nem exception |
| TC14 | San pham khong co trong gio hang | Unhappy Path | Nem `RuntimeException`, cartRepository.save khong duoc goi |

**Mo ta ki thuat TC13 (san pham bi xoa):**

```
Admin xoa san pham X khoi he thong
productRepository.findById(productId) tra ve Optional.empty()
Nhung CartItem voi productId = X van con trong gio cua user
User goi removeProductFromCart(userId, productId)
Service dung removeIf() de xoa theo productId (khong can goi productRepository)
Xoa thanh cong, cartRepository.save(gioSachHon) duoc goi
```

Thiet ke nay dam bao nguoi dung co the don dep gio hang khi san pham het kinh doanh.

---

### So do luong ArgumentCaptor

Trong nhieu test case, `ArgumentCaptor<ShoppingCart>` duoc dung de bat doi tuong `ShoppingCart` duoc truyen vao `cartRepository.save()` va kiem tra chinh xac:

```java
// Bat doi tuong duoc truyen vao save()
ArgumentCaptor<ShoppingCart> captor = ArgumentCaptor.forClass(ShoppingCart.class);
verify(cartRepository).save(captor.capture());

// Lay doi tuong bi bat va kiem tra
ShoppingCart savedCart = captor.getValue();
assertEquals(5, savedCart.getItems().get(0).getQuantity());
assertEquals(150000.0, savedCart.getItems().get(0).getPrice());
```

Ky thuat nay quan trong hon `thenReturn()` don gian vi no kiem tra duoc chinh xac **du lieu thuc su duoc luu** vao database (qua repository), dam bao logic nghiep vu hoat dong dung.

---

## Ket qua chay test

Tong so test cases: **14**
Ket qua: **14/14 PASSED**

| Phuong thuc | So test | Ket qua |
|---|---|---|
| `addProductToCart` | 7 | PASSED |
| `updateProductQuantity` | 4 | PASSED |
| `removeProductFromCart` | 3 | PASSED |
