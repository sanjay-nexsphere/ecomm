package com.smashpoint.order.service.impl;

import com.smashpoint.auth.entities.Address;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.AddressRepository;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.cart.entities.Cart;
import com.smashpoint.cart.entities.CartItem;
import com.smashpoint.cart.service.CartService;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.common.StorageService;
import com.smashpoint.content.entities.DeliveryPincode;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.beans.Reservation;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.marketing.beans.CouponApplication;
import com.smashpoint.marketing.entities.Coupon;
import com.smashpoint.marketing.service.CouponService;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.beans.AddressInput;
import com.smashpoint.order.beans.CheckoutRequest;
import com.smashpoint.order.beans.CheckoutResponse;
import com.smashpoint.order.beans.OrderView;
import com.smashpoint.order.beans.QuoteItem;
import com.smashpoint.order.beans.QuoteRequest;
import com.smashpoint.order.beans.QuoteResponse;
import com.smashpoint.order.beans.Result;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.AddressSnapshot;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderEventType;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.service.*;
import com.smashpoint.order.service.CheckoutService;
import com.smashpoint.order.service.OrderFinalizer;
import com.smashpoint.order.service.OrderViewAssembler;
import com.smashpoint.payment.beans.PaymentInitView;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.service.PaymentService;
import com.smashpoint.security.AuthUser;
import java.time.format.DateTimeFormatter;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Quote and checkout orchestration. All money is integer paise and product prices are
 * GST-inclusive. Stock is reserved atomically before the order is persisted; reservations
 * expire automatically when payment is not completed within the payment window.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CheckoutServiceImpl implements CheckoutService {

    private static final DateTimeFormatter ORDER_DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final CartService cartService;
    private final CouponService couponService;
    private final ContentService contentService;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final OrderRepository orderRepository;
    private final OrderFinalizer orderFinalizer;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final OrderViewAssembler viewAssembler;
    private final StorageService storageService;

    @Transactional(readOnly = true)
    public QuoteResponse quote(AuthUser auth, String cartToken, QuoteRequest request) {
        rejectStaff(auth);
        Cart cart = cartService.getForCheckout(auth, cartToken);
        AddressSnapshot shipping = resolveShipping(auth, request.addressId(), request.shippingAddress());
        Calculation calculation = calculate(cart, request.paymentMethod(), shipping,
                userId(auth), request.couponCode());
        DeliveryPincode pincode = calculation.serviceable() ? calculation.pincode() : null;
        List<QuoteItem> items = calculation.lines().stream()
                .map(line -> new QuoteItem(line.variant().getId(),
                        line.variant().getProduct().getId(), line.variant().getProduct().getName(),
                        line.variant().getSku(), storageService.url(line.variant().getImageUrl() != null
                        ? line.variant().getImageUrl() : line.variant().getProduct().getPrimaryImageUrl()),
                        line.quantity(), line.unitPrice(), line.mrp(), line.discountedLine(),
                        line.taxRate()))
                .toList();
        return new QuoteResponse(items, calculation.subtotal(), calculation.discount(),
                calculation.shippingFee(), calculation.codFee(), calculation.taxIncluded(),
                calculation.total(), calculation.couponCode(), calculation.couponTitle(),
                calculation.discount(), calculation.freeShippingCoupon(), request.paymentMethod(),
                calculation.codAvailable(), calculation.codReason(), calculation.serviceable(),
                calculation.serviceabilityMessage(),
                pincode == null ? 0 : pincode.getEtaMinDays(), pincode == null ? 0 : pincode.getEtaMaxDays(),
                shipping.getPincode(), shipping.getCity(), shipping.getState(), "INR");
    }

    @Transactional
    public CheckoutResponse checkout(AuthUser auth, String cartToken,
                                               CheckoutRequest request) {
        rejectStaff(auth);
        if (!request.acceptTerms()) {
            throw ApiException.badRequest("Please accept the terms, returns policy and privacy notice.");
        }
        Order existing = orderRepository.findByIdempotencyKey(request.idempotencyKey()).orElse(null);
        if (existing != null) {
            assertCanReplay(existing, auth);
            return new CheckoutResponse(orderView(existing, true), null,
                    existing.getStatus() == OrderStatus.PAYMENT_PENDING,
                    "This checkout was already submitted. Your order is " + existing.getOrderNumber() + ".");
        }

        Cart cart = cartService.getForCheckout(auth, cartToken);
        AddressSnapshot shipping = resolveShipping(auth, request.addressId(), request.shippingAddress());
        AddressSnapshot billing = Boolean.FALSE.equals(request.billingSameAsShipping())
                ? resolveBilling(request.billingAddress(), shipping) : shipping;
        User user = registeredUser(auth);
        Contact contact = resolveContact(auth, user, request);
        Calculation calculation = calculate(cart, request.paymentMethod(), shipping,
                userId(auth), request.couponCode());
        if (!calculation.serviceable()) {
            throw ApiException.badRequest(calculation.serviceabilityMessage());
        }
        if (request.paymentMethod() == PaymentMethod.COD) {
            if (!calculation.codAvailable()) {
                throw ApiException.badRequest(calculation.codReason());
            }
        }

        Order order = new Order();
        order.setOrderNumber(nextOrderNumber());
        order.setUser(user);
        if (user == null) {
            order.setGuestName(contact.name());
            order.setGuestEmail(contact.email());
            order.setGuestPhone(contact.phone());
        }
        order.setCustomerName(contact.name());
        order.setCustomerEmail(contact.email());
        order.setCustomerPhone(contact.phone());
        order.setStatus(OrderStatus.PAYMENT_PENDING);
        order.setPaymentStatus(PaymentStatus.PENDING);
        order.setPaymentMethod(request.paymentMethod());
        order.setSubtotal(calculation.subtotal());
        order.setDiscount(calculation.discount());
        order.setShippingFee(calculation.shippingFee());
        order.setCodFee(calculation.codFee());
        order.setTaxIncluded(calculation.taxIncluded());
        order.setTotal(calculation.total());
        order.setCouponCode(calculation.couponCode());
        order.setCouponTitle(calculation.couponTitle());
        order.setShippingAddress(shipping);
        order.setBillingAddress(billing);
        order.setCustomerNote(request.customerNote());
        order.setIdempotencyKey(request.idempotencyKey());
        order.setPlacedAt(Instant.now());
        order.setReservationExpiresAt(Instant.now().plusSeconds(
                contentSettingsReservationMinutes() * 60L));
        order.setSource(auth.guest() ? "GUEST_WEB" : "WEB");

        List<Reservation> acquired = new ArrayList<>();
        try {
            for (Line line : calculation.lines()) {
                Reservation reservation = inventoryService.reserve(
                        line.variant().getId(), line.quantity(), null, "CHECKOUT", order.getOrderNumber());
                acquired.add(reservation);
                OrderItem item = new OrderItem();
                item.setOrder(order);
                item.setProduct(line.variant().getProduct());
                item.setVariant(line.variant());
                item.setProductName(line.variant().getProduct().getName());
                item.setSku(line.variant().getSku());
                item.setBrand(line.variant().getProduct().getBrand());
                item.setOptionSummary(optionSummary(line.variant()));
                item.setImageUrl(line.variant().getImageUrl() != null
                        ? line.variant().getImageUrl() : line.variant().getProduct().getPrimaryImageUrl());
                item.setHsnCode(line.variant().getProduct().getHsnCode() != null
                        ? line.variant().getProduct().getHsnCode()
                        : line.variant().getProduct().getCategory().getHsnCode());
                item.setQuantity(line.quantity());
                item.setUnitPrice(line.unitPrice());
                item.setMrp(line.mrp());
                item.setDiscountShare(line.discountShare());
                item.setLineTotal(line.discountedLine());
                item.setTaxableValue(line.taxableValue());
                item.setTaxAmount(line.taxAmount());
                item.setTaxRate(line.taxRate());
                item.setWarehouseId(reservation.warehouseId());
                item.setInventoryId(reservation.inventoryId());
                order.getItems().add(item);
            }
            order.getEvents().add(OrderEvent.of(order, OrderEventType.PLACED,
                    "Checkout submitted. Stock reserved for " + contentSettingsReservationMinutes()
                            + " minutes while payment is completed.", auth.guest() ? "guest" : "customer"));
            orderRepository.save(order);
        } catch (RuntimeException ex) {
            for (Reservation reservation : acquired) {
                inventoryService.releaseReservation(reservation, "CHECKOUT", order.getOrderNumber(),
                        "Checkout could not be completed");
            }
            throw ex;
        }

        if (user != null && Boolean.TRUE.equals(request.saveAddress())) {
            saveAddressIfNeeded(user, shipping);
        }
        cartService.clear(cart);

        if (request.paymentMethod() == PaymentMethod.COD) {
            var cod = paymentService.createCodAttempt(order);
            Result result = orderFinalizer.confirmCod(order, cod,
                    auth.guest() ? "guest" : "customer");
            if (!result.confirmed()) {
                throw ApiException.conflict("RESERVATION_LOST", result.message());
            }
            return new CheckoutResponse(orderView(order, true), null, false,
                    "Order confirmed. Pay cash when it arrives.");
        }

        PaymentInitView payment = null;
        String message = "Order placed. Complete the payment to confirm it.";
        try {
            payment = paymentService.initiate(order, request.paymentMethod());
        } catch (ApiException ex) {
            log.warn("Order {} created but payment initiation failed: {}", order.getOrderNumber(), ex.getMessage());
            message = "Order placed, but the payment could not be started. Retry payment from your order page.";
            order.getEvents().add(OrderEvent.of(order, OrderEventType.PAYMENT_FAILED,
                    "Payment could not be started: " + ex.getMessage(), "system"));
            orderRepository.save(order);
        }
        return new CheckoutResponse(orderView(order, true), payment, true, message);
    }

    // ------------------------------------------------------------------ calculations

    private void rejectStaff(AuthUser auth) {
        if (auth != null && auth.isStaff()) {
            throw ApiException.forbidden("Staff accounts cannot place customer orders. Use the admin console.");
        }
    }

    private Calculation calculate(Cart cart, PaymentMethod method, AddressSnapshot shipping,
                                  Long userId, String couponCode) {
        StoreSettings settings = contentService.settings();
        DeliveryPincode pincode = null;
        boolean serviceable = false;
        String serviceabilityMessage;
        try {
            pincode = contentService.requireServiceable(shipping.getPincode());
            serviceable = true;
            serviceabilityMessage = "Delivering to " + pincode.getCity() + " in "
                    + pincode.getEtaMinDays() + "–" + pincode.getEtaMaxDays() + " business days.";
        } catch (ApiException ex) {
            serviceabilityMessage = ex.getMessage();
        }

        long subtotal = 0;
        for (CartItem item : cart.getItems()) {
            subtotal += item.getVariant().getPrice() * item.getQuantity();
        }
        String effectiveCoupon = couponCode != null && !couponCode.isBlank()
                ? couponCode : cart.getCouponCode();
        CouponApplication application = null;
        if (effectiveCoupon != null && !effectiveCoupon.isBlank()) {
            application = couponService.validate(effectiveCoupon, userId, subtotal,
                    cartService.couponLines(cart));
        }
        long discount = application == null ? 0 : application.discount();
        boolean freeShippingCoupon = application != null && application.freeShipping();
        Map<Long, Long> allocations = allocateDiscount(cart, application);
        long discountedSubtotal = Math.max(subtotal - discount, 0);
        boolean freeShipping = freeShippingCoupon
                || discountedSubtotal >= settings.getFreeShippingThreshold();
        long shippingFee = freeShipping ? 0 : settings.getStandardShippingFee();
        long codFee = 0;
        if (method == PaymentMethod.COD) {
            codFee = settings.getCodFee();
        }
        long preCodTotal = discountedSubtotal + shippingFee;
        if (method == PaymentMethod.COD && preCodTotal + codFee > settings.getCodOrderLimit()) {
            codFee = 0;
            preCodTotal = -1;
        }
        long total = preCodTotal < 0 ? discountedSubtotal + shippingFee : preCodTotal + codFee;
        boolean codAvailable = method == PaymentMethod.COD
                ? pincode != null && pincode.isCodAvailable() && preCodTotal >= 0
                : pincode != null && pincode.isCodAvailable();
        String codReason = null;
        if (!serviceable) {
            codReason = "Cash on delivery is not available because this PIN code is not serviceable.";
        } else if (pincode != null && !pincode.isCodAvailable()) {
            codReason = "Cash on delivery is not available for this PIN code.";
        } else if (method == PaymentMethod.COD && preCodTotal < 0) {
            codReason = "Cash on delivery is available only for orders up to Rs. "
                    + settings.getCodOrderLimit() / 100 + ".";
        }

        List<Line> lines = new ArrayList<>();
        long taxIncluded = 0;
        for (CartItem item : cart.getItems()) {
            ProductVariant variant = item.getVariant();
            Product product = variant.getProduct();
            long gross = variant.getPrice() * item.getQuantity();
            long share = allocations.getOrDefault(item.getId(), 0L);
            long discountedLine = Math.max(gross - share, 0);
            int rate = product.effectiveTaxRate();
            long tax = discountedLine - Math.round(discountedLine * 100.0 / (100.0 + rate));
            taxIncluded += tax;
            lines.add(new Line(variant, item.getQuantity(), variant.getPrice(), variant.getMrp(),
                    share, discountedLine, Math.max(discountedLine - tax, 0), tax, rate));
        }

        return new Calculation(lines, subtotal, discount, shippingFee, codFee, taxIncluded, total,
                application == null ? null : application.coupon().getCode(),
                application == null ? null : application.coupon().getTitle(),
                freeShippingCoupon, serviceable, serviceabilityMessage, pincode,
                codAvailable, codReason);
    }

    private Map<Long, Long> allocateDiscount(Cart cart, CouponApplication application) {
        Map<Long, Long> result = new LinkedHashMap<>();
        if (application == null || application.discount() <= 0) {
            return result;
        }
        Coupon coupon = application.coupon();
        List<CartItem> eligible = cart.getItems().stream()
                .filter(item -> isEligible(coupon, item.getVariant().getProduct()))
                .toList();
        long eligibleTotal = eligible.stream()
                .mapToLong(i -> i.getVariant().getPrice() * i.getQuantity()).sum();
        if (eligibleTotal <= 0) {
            return result;
        }
        long remaining = application.discount();
        for (int i = 0; i < eligible.size(); i++) {
            CartItem item = eligible.get(i);
            long share;
            if (i == eligible.size() - 1) {
                share = remaining;
            } else {
                long line = item.getVariant().getPrice() * item.getQuantity();
                share = Math.round(application.discount() * (line / (double) eligibleTotal));
                share = Math.min(share, remaining);
                share = Math.min(share, line);
            }
            result.put(item.getId(), share);
            remaining -= share;
        }
        return result;
    }

    private boolean isEligible(Coupon coupon, Product product) {
        if (coupon.getProductIds().isEmpty() && coupon.getCategoryIds().isEmpty()) {
            return true;
        }
        return coupon.getProductIds().contains(product.getId())
                || coupon.getCategoryIds().contains(product.getCategory().getId());
    }

    // ------------------------------------------------------------------ address & contact

    private AddressSnapshot resolveShipping(AuthUser auth, Long addressId,
                                            AddressInput input) {
        if (addressId != null) {
            User user = registeredUser(auth);
            if (user == null) {
                throw ApiException.badRequest("Sign in to use a saved address.");
            }
            Address address = addressRepository.findById(addressId)
                    .filter(a -> a.getUser().getId().equals(user.getId()))
                    .orElseThrow(() -> ApiException.notFound("Address not found."));
            return AddressSnapshot.of(address.getFullName(), address.getPhone(), address.getLine1(),
                    address.getLine2(), address.getCity(), address.getState(), address.getPincode(),
                    address.getCountry());
        }
        if (input == null) {
            throw ApiException.badRequest("Add a delivery address to continue.");
        }
        return AddressSnapshot.of(input.fullName(), input.phone(), input.line1(), input.line2(),
                input.city(), input.state(), input.pincode(),
                input.country() == null || input.country().isBlank() ? "India" : input.country());
    }

    private AddressSnapshot resolveBilling(AddressInput input, AddressSnapshot fallback) {
        if (input == null) {
            return fallback;
        }
        return AddressSnapshot.of(input.fullName(), input.phone(), input.line1(), input.line2(),
                input.city(), input.state(), input.pincode(),
                input.country() == null || input.country().isBlank() ? "India" : input.country());
    }

    private Contact resolveContact(AuthUser auth, User user, CheckoutRequest request) {
        String email = normalizeEmail(request.contactEmail());
        String phone = normalizePhone(request.contactPhone());
        String name = user != null ? user.getName() : request.shippingAddress() != null
                ? request.shippingAddress().fullName() : "Guest";
        if (user != null) {
            if (email == null) {
                email = user.getEmail();
            }
            if (phone == null) {
                phone = user.getPhone();
            }
        } else if (auth != null && auth.guest()) {
            String verified = auth.guestContact();
            boolean matches = (verified != null && email != null && verified.equalsIgnoreCase(email))
                    || (verified != null && phone != null && verified.equals(phone));
            if (!matches) {
                throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "VERIFY_CONTACT",
                        "Verify the email or mobile number used for this guest order.");
            }
            if (email == null && phone == null) {
                if (verified != null && verified.contains("@")) {
                    email = verified;
                } else {
                    phone = verified;
                }
            }
        } else {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "VERIFY_CONTACT",
                    "Verify your mobile or email before checking out.");
        }
        if (email == null && phone == null) {
            throw ApiException.badRequest("Enter an email address or mobile number for order updates.");
        }
        return new Contact(name, email, phone);
    }

    private User registeredUser(AuthUser auth) {
        if (auth == null || auth.id() == null) {
            return null;
        }
        return userRepository.findActiveById(auth.id())
                .orElseThrow(() -> ApiException.notFound("User not found."));
    }

    private Long userId(AuthUser auth) {
        return auth == null ? null : auth.id();
    }

    private void saveAddressIfNeeded(User user, AddressSnapshot shipping) {
        List<Address> existing = addressRepository.findByUserIdOrderByDefaultShippingDescCreatedAtDesc(user.getId());
        boolean duplicate = existing.stream().anyMatch(a -> a.getPincode().equals(shipping.getPincode())
                && a.getLine1().equalsIgnoreCase(shipping.getLine1())
                && a.getPhone().equals(shipping.getPhone()));
        if (duplicate) {
            return;
        }
        if (existing.size() >= 10) {
            return;
        }
        Address address = new Address();
        address.setUser(user);
        address.setLabel("Delivery");
        address.setFullName(shipping.getFullName());
        address.setPhone(shipping.getPhone());
        address.setLine1(shipping.getLine1());
        address.setLine2(shipping.getLine2());
        address.setCity(shipping.getCity());
        address.setState(shipping.getState());
        address.setPincode(shipping.getPincode());
        address.setCountry(shipping.getCountry());
        address.setDefaultShipping(existing.isEmpty());
        address.setDefaultBilling(existing.isEmpty());
        addressRepository.save(address);
    }

    private void assertCanReplay(Order order, AuthUser auth) {
        if (auth != null && auth.id() != null && order.getUser() != null
                && auth.id().equals(order.getUser().getId())) {
            return;
        }
        if (auth != null && auth.guest() && auth.guestContact() != null
                && (auth.guestContact().equalsIgnoreCase(order.getGuestEmail())
                || auth.guestContact().equals(order.getGuestPhone()))) {
            return;
        }
        throw ApiException.conflict("IDEMPOTENCY_CONFLICT",
                "That checkout reference belongs to a different session. Please refresh your bag.");
    }

    public OrderView orderView(Order order, boolean includeHistory) {
        return viewAssembler.assemble(order, includeHistory);
    }

    private String nextOrderNumber() {
        String prefix = contentService.settings().getOrderPrefix();
        if (prefix == null || prefix.isBlank()) {
            prefix = "SP";
        }
        String date = ZonedDateTime.now(ZoneId.of("Asia/Kolkata")).format(ORDER_DATE);
        for (int attempt = 0; attempt < 12; attempt++) {
            String candidate = prefix + "-" + date + "-"
                    + String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
            if (orderRepository.findByOrderNumber(candidate).isEmpty()) {
                return candidate;
            }
        }
        return prefix + "-" + date + "-" + System.nanoTime() % 1_000_000;
    }

    private long contentSettingsReservationMinutes() {
        return 15;
    }

    private String optionSummary(ProductVariant variant) {
        if (variant.getOptionValues().isEmpty()) {
            return null;
        }
        return variant.getOptionValues().stream()
                .map(v -> v.getAttribute().getLabel() + ": " + v.getValue())
                .reduce((a, b) -> a + " · " + b).orElse(null);
    }

    private String normalizeEmail(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return ContactUtils.normalize(value);
        } catch (Exception ex) {
            throw ApiException.badRequest("Enter a valid email address.");
        }
    }

    private String normalizePhone(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return ContactUtils.normalize(value);
        } catch (Exception ex) {
            throw ApiException.badRequest("Enter a valid 10-digit mobile number.");
        }
    }

    private record Contact(String name, String email, String phone) {
    }

    private record Line(ProductVariant variant, int quantity, long unitPrice, long mrp,
                        long discountShare, long discountedLine, long taxableValue,
                        long taxAmount, int taxRate) {
    }

    private record Calculation(List<Line> lines, long subtotal, long discount, long shippingFee,
                               long codFee, long taxIncluded, long total, String couponCode,
                               String couponTitle, boolean freeShippingCoupon, boolean serviceable,
                               String serviceabilityMessage, DeliveryPincode pincode,
                               boolean codAvailable, String codReason) {
    }
}
