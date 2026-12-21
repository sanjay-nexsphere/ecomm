package com.smashpoint.order.service;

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
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.AddressSnapshot;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderRepository;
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

public interface CheckoutService {

    public QuoteResponse quote(AuthUser auth, String cartToken, QuoteRequest request);

    public CheckoutResponse checkout(AuthUser auth, String cartToken, CheckoutRequest request);

    public OrderView orderView(Order order, boolean includeHistory);
}
