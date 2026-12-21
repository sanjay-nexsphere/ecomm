package com.smashpoint.marketing.service.impl;

import com.smashpoint.common.ApiException;
import com.smashpoint.marketing.beans.*;
import com.smashpoint.marketing.beans.CouponApplication;
import com.smashpoint.marketing.beans.CouponLine;
import com.smashpoint.marketing.beans.CouponRequest;
import com.smashpoint.marketing.beans.CouponView;
import com.smashpoint.marketing.controller.*;
import com.smashpoint.marketing.entities.*;
import com.smashpoint.marketing.entities.Coupon;
import com.smashpoint.marketing.entities.DiscountType;
import com.smashpoint.marketing.repository.*;
import com.smashpoint.marketing.repository.CouponRepository;
import com.smashpoint.marketing.service.*;
import com.smashpoint.marketing.service.CouponService;
import com.smashpoint.order.repository.OrderRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CouponServiceImpl implements CouponService {

    private final CouponRepository couponRepository;
    private final OrderRepository orderRepository;

    @Transactional(readOnly = true)
    public CouponApplication validate(String rawCode, Long userId, long subtotal,
                                                    List<CouponLine> lines) {
        String code = rawCode == null ? "" : rawCode.trim().toUpperCase(Locale.ROOT);
        if (code.isBlank()) {
            throw ApiException.badRequest("Enter a coupon code.");
        }
        Coupon coupon = couponRepository.findByCodeIgnoreCase(code)
                .orElseThrow(() -> couponRejected("That coupon code does not exist."));
        Instant now = Instant.now();
        if (!coupon.isActive()) {
            throw couponRejected("This coupon is no longer active.");
        }
        if (coupon.getStartsAt() != null && now.isBefore(coupon.getStartsAt())) {
            throw couponRejected("This coupon is not valid yet.");
        }
        if (coupon.getEndsAt() != null && now.isAfter(coupon.getEndsAt())) {
            throw couponRejected("This coupon has expired.");
        }
        if (coupon.getUsageLimit() != null && coupon.getUsageLimit() > 0
                && coupon.getUsageCount() >= coupon.getUsageLimit()) {
            throw couponRejected("This coupon has reached its usage limit.");
        }
        if (subtotal < coupon.getMinOrderValue()) {
            throw couponRejected("Add items worth ₹" + (coupon.getMinOrderValue() / 100)
                    + " or more to use " + coupon.getCode() + ".");
        }
        if (coupon.isFirstOrderOnly()) {
            if (userId == null) {
                throw couponRejected("Sign in to use this first-order coupon.");
            }
            if (orderRepository.countSuccessfulOrders(userId) > 0) {
                throw couponRejected("This coupon is valid only on your first order.");
            }
        }
        if (userId != null && coupon.getPerCustomerLimit() != null && coupon.getPerCustomerLimit() > 0) {
            long used = orderRepository.countCouponUse(userId, coupon.getCode());
            if (used >= coupon.getPerCustomerLimit()) {
                throw couponRejected("You have already used this coupon the maximum number of times.");
            }
        }
        long eligibleSubtotal = 0;
        for (CouponLine line : lines) {
            boolean eligible = (coupon.getProductIds().isEmpty() && coupon.getCategoryIds().isEmpty())
                    || coupon.getProductIds().contains(line.productId())
                    || coupon.getCategoryIds().contains(line.categoryId());
            if (eligible) {
                eligibleSubtotal += line.lineTotal();
            }
        }
        if (eligibleSubtotal <= 0) {
            throw couponRejected("This coupon is not valid for the items in your cart.");
        }
        long discount = 0;
        boolean freeShipping = coupon.getType() == DiscountType.FREE_SHIPPING;
        if (coupon.getType() == DiscountType.PERCENT) {
            discount = Math.round(eligibleSubtotal * (coupon.getValue() / 100.0));
            if (coupon.getMaxDiscount() > 0) {
                discount = Math.min(discount, coupon.getMaxDiscount());
            }
        } else if (coupon.getType() == DiscountType.FLAT) {
            discount = Math.min(coupon.getValue(), eligibleSubtotal);
        }
        discount = Math.min(discount, subtotal);
        return new CouponApplication(coupon, discount, freeShipping, eligibleSubtotal);
    }

    @Transactional
    public void incrementUsage(String code) {
        couponRepository.findByCodeIgnoreCase(code)
                .ifPresent(coupon -> couponRepository.incrementUsage(coupon.getId()));
    }

    @Transactional(readOnly = true)
    public List<CouponView> publicOffers() {
        return couponRepository.findPublic(Instant.now()).stream().map(this::view).toList();
    }

    @Transactional(readOnly = true)
    public List<CouponView> adminCoupons() {
        return couponRepository.findAll(org.springframework.data.domain.Sort.by("createdAt").descending())
                .stream().map(this::view).toList();
    }

    @Transactional
    public CouponView create(CouponRequest request) {
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (couponRepository.existsByCodeIgnoreCase(code)) {
            throw ApiException.conflict("COUPON_EXISTS", "That coupon code already exists.");
        }
        Coupon coupon = new Coupon();
        apply(coupon, request, code);
        coupon.setUsageCount(0);
        couponRepository.save(coupon);
        return view(coupon);
    }

    @Transactional
    public CouponView update(Long id, CouponRequest request) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Coupon not found."));
        String code = request.code().trim().toUpperCase(Locale.ROOT);
        if (couponRepository.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw ApiException.conflict("COUPON_EXISTS", "That coupon code already exists.");
        }
        apply(coupon, request, code);
        couponRepository.save(coupon);
        return view(coupon);
    }

    @Transactional
    public void deactivate(Long id) {
        Coupon coupon = couponRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Coupon not found."));
        coupon.setActive(false);
        couponRepository.save(coupon);
    }

    private void apply(Coupon coupon, CouponRequest request, String code) {
        if (request.endsAt() != null && request.startsAt() != null
                && !request.endsAt().isAfter(request.startsAt())) {
            throw ApiException.badRequest("The coupon end must be after its start.");
        }
        if (request.type() == DiscountType.PERCENT
                && (request.value() <= 0 || request.value() > 90)) {
            throw ApiException.badRequest("Percentage discount must be between 1 and 90.");
        }
        if (request.type() == DiscountType.FLAT && request.value() <= 0) {
            throw ApiException.badRequest("Enter a flat discount amount.");
        }
        coupon.setCode(code);
        coupon.setTitle(request.title().trim());
        coupon.setDescription(request.description());
        coupon.setType(request.type());
        coupon.setValue(request.value());
        coupon.setMaxDiscount(request.maxDiscount());
        coupon.setMinOrderValue(request.minOrderValue());
        coupon.setStartsAt(request.startsAt());
        coupon.setEndsAt(request.endsAt());
        if (request.active() != null) {
            coupon.setActive(request.active());
        }
        if (request.usageLimit() != null) {
            coupon.setUsageLimit(request.usageLimit());
        }
        if (request.perCustomerLimit() != null) {
            coupon.setPerCustomerLimit(request.perCustomerLimit());
        }
        if (request.firstOrderOnly() != null) {
            coupon.setFirstOrderOnly(request.firstOrderOnly());
        }
        if (request.publicOffer() != null) {
            coupon.setPublicOffer(request.publicOffer());
        }
        coupon.setFreeShipping(request.type() == DiscountType.FREE_SHIPPING);
        coupon.setCategoryIds(request.categoryIds() == null ? new ArrayList<>() : request.categoryIds());
        coupon.setProductIds(request.productIds() == null ? new ArrayList<>() : request.productIds());
        coupon.setTerms(request.terms());
    }

    public CouponView view(Coupon coupon) {
        return new CouponView(coupon.getId(), coupon.getCode(), coupon.getTitle(),
                coupon.getDescription(), coupon.getType().name(), coupon.getValue(),
                coupon.getMaxDiscount(), coupon.getMinOrderValue(), coupon.getStartsAt(), coupon.getEndsAt(),
                coupon.isActive(), coupon.getUsageLimit(), coupon.getUsageCount(),
                coupon.getPerCustomerLimit(), coupon.isFirstOrderOnly(), coupon.isPublicOffer(),
                coupon.isFreeShipping(), List.copyOf(coupon.getCategoryIds()),
                List.copyOf(coupon.getProductIds()), coupon.getTerms(), coupon.getCreatedAt());
    }

    private ApiException couponRejected(String message) {
        return new ApiException(org.springframework.http.HttpStatus.BAD_REQUEST, "COUPON_REJECTED", message);
    }
}
