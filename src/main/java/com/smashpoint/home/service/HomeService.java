package com.smashpoint.home.service;

import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.catalog.beans.CategorySummary;
import com.smashpoint.catalog.beans.ProductQuery;
import com.smashpoint.catalog.beans.ProductSummary;
import com.smashpoint.catalog.service.CatalogService;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.home.beans.*;
import com.smashpoint.home.beans.HomeResponse;
import com.smashpoint.home.beans.HomeShelf;
import com.smashpoint.home.beans.HomeStats;
import com.smashpoint.home.controller.*;
import com.smashpoint.marketing.service.CouponService;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.review.entities.ReviewStatus;
import com.smashpoint.review.repository.ReviewRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface HomeService {

    public HomeResponse home();
}
