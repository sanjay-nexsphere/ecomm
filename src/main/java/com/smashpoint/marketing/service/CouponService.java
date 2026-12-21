package com.smashpoint.marketing.service;

import com.smashpoint.common.ApiException;
import com.smashpoint.marketing.beans.*;
import com.smashpoint.marketing.beans.CouponApplication;
import com.smashpoint.marketing.beans.CouponLine;
import com.smashpoint.marketing.beans.CouponRequest;
import com.smashpoint.marketing.beans.CouponView;
import com.smashpoint.marketing.controller.*;
import com.smashpoint.marketing.entities.*;
import com.smashpoint.marketing.entities.Coupon;
import com.smashpoint.marketing.repository.*;
import com.smashpoint.marketing.repository.CouponRepository;
import com.smashpoint.order.repository.OrderRepository;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface CouponService {

    public CouponApplication validate(String rawCode, Long userId, long subtotal, List<CouponLine> lines);

    public void incrementUsage(String code);

    public List<CouponView> publicOffers();

    public List<CouponView> adminCoupons();

    public CouponView create(CouponRequest request);

    public CouponView update(Long id, CouponRequest request);

    public void deactivate(Long id);

    public CouponView view(Coupon coupon);
}
