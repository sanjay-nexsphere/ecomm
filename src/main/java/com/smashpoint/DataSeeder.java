package com.smashpoint;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.Address;
import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.AddressRepository;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.auth.service.*;
import com.smashpoint.catalog.beans.*;
import com.smashpoint.catalog.controller.*;
import com.smashpoint.catalog.entities.*;
import com.smashpoint.catalog.entities.AttributeDefinition;
import com.smashpoint.catalog.entities.AttributeScope;
import com.smashpoint.catalog.entities.AttributeType;
import com.smashpoint.catalog.entities.Category;
import com.smashpoint.catalog.entities.Product;
import com.smashpoint.catalog.entities.ProductAttributeValue;
import com.smashpoint.catalog.entities.ProductVariant;
import com.smashpoint.catalog.entities.VariantAttributeValue;
import com.smashpoint.catalog.jobs.*;
import com.smashpoint.catalog.repository.*;
import com.smashpoint.catalog.repository.AttributeDefinitionRepository;
import com.smashpoint.catalog.repository.CategoryRepository;
import com.smashpoint.catalog.repository.ProductRepository;
import com.smashpoint.catalog.repository.ProductVariantRepository;
import com.smashpoint.catalog.service.*;
import com.smashpoint.common.BaseEntity;
import com.smashpoint.complaint.beans.*;
import com.smashpoint.complaint.controller.*;
import com.smashpoint.complaint.entities.*;
import com.smashpoint.complaint.entities.AuthorType;
import com.smashpoint.complaint.entities.Complaint;
import com.smashpoint.complaint.entities.ComplaintCategory;
import com.smashpoint.complaint.entities.ComplaintMessage;
import com.smashpoint.complaint.entities.ComplaintPriority;
import com.smashpoint.complaint.entities.ComplaintStatus;
import com.smashpoint.complaint.repository.*;
import com.smashpoint.complaint.repository.ComplaintRepository;
import com.smashpoint.complaint.service.*;
import com.smashpoint.config.AppProperties;
import com.smashpoint.content.beans.*;
import com.smashpoint.content.controller.*;
import com.smashpoint.content.entities.*;
import com.smashpoint.content.entities.Banner;
import com.smashpoint.content.entities.CmsPage;
import com.smashpoint.content.entities.DeliveryPincode;
import com.smashpoint.content.entities.StoreSettings;
import com.smashpoint.content.repository.*;
import com.smashpoint.content.repository.BannerRepository;
import com.smashpoint.content.repository.CmsPageRepository;
import com.smashpoint.content.repository.DeliveryPincodeRepository;
import com.smashpoint.content.service.*;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.entities.Warehouse;
import com.smashpoint.inventory.repository.WarehouseRepository;
import com.smashpoint.inventory.service.InventoryService;
import com.smashpoint.marketing.entities.Coupon;
import com.smashpoint.marketing.entities.DiscountType;
import com.smashpoint.marketing.repository.CouponRepository;
import com.smashpoint.order.beans.*;
import com.smashpoint.order.controller.*;
import com.smashpoint.order.entities.*;
import com.smashpoint.order.entities.AddressSnapshot;
import com.smashpoint.order.entities.Order;
import com.smashpoint.order.entities.OrderEvent;
import com.smashpoint.order.entities.OrderEventType;
import com.smashpoint.order.entities.OrderItem;
import com.smashpoint.order.entities.OrderItemStatus;
import com.smashpoint.order.entities.OrderStatus;
import com.smashpoint.order.entities.PaymentStatus;
import com.smashpoint.order.repository.*;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.order.service.*;
import com.smashpoint.payment.beans.*;
import com.smashpoint.payment.controller.*;
import com.smashpoint.payment.entities.*;
import com.smashpoint.payment.entities.Payment;
import com.smashpoint.payment.entities.PaymentAttemptStatus;
import com.smashpoint.payment.entities.PaymentMethod;
import com.smashpoint.payment.entities.PaymentProviderType;
import com.smashpoint.payment.repository.*;
import com.smashpoint.payment.repository.PaymentRepository;
import com.smashpoint.payment.service.*;
import com.smashpoint.payment.service.impl.*;
import com.smashpoint.review.entities.Review;
import com.smashpoint.review.entities.ReviewStatus;
import com.smashpoint.review.repository.ReviewRepository;
import com.smashpoint.wishlist.entities.StockAlert;
import com.smashpoint.wishlist.entities.WishlistItem;
import com.smashpoint.wishlist.repository.StockAlertRepository;
import com.smashpoint.wishlist.repository.WishlistRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements ApplicationRunner {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final AddressRepository addressRepository;
    private final PasswordEncoder passwordEncoder;
    private final CategoryRepository categoryRepository;
    private final AttributeDefinitionRepository attributeRepository;
    private final ProductRepository productRepository;
    private final ProductVariantRepository variantRepository;
    private final InventoryService inventoryService;
    private final WarehouseRepository warehouseRepository;
    private final DeliveryPincodeRepository pincodeRepository;
    private final ContentService contentService;
    private final CouponRepository couponRepository;
    private final BannerRepository bannerRepository;
    private final CmsPageRepository pageRepository;
    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final ReviewRepository reviewRepository;
    private final ComplaintRepository complaintRepository;
    private final WishlistRepository wishlistRepository;
    private final StockAlertRepository stockAlertRepository;

    private final Map<String, Product> productCache = new LinkedHashMap<>();
    private Warehouse bengaluru;
    private Warehouse delhi;
    private Warehouse mumbai;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!appProperties.getSeed().isEnabled()) {
            return;
        }
        seedSettings();
        seedWarehouses();
        seedPincodes();
        Map<String, User> users = seedUsers();
        seedCatalog();
        seedCoupons();
        seedBanners();
        seedPages();
        seedOrdersAndReviews(users);
        seedComplaints(users);
        seedWishlist(users);
        log.info("SmashPoint demo data ready. Admin: admin@smashpoint.in / Admin@12345 · "
                + "Customer: demo@smashpoint.in / Customer@12345");
    }

    // ------------------------------------------------------------------ settings & locations

    private void seedSettings() {
        // Creates the settings row from app.store-settings defaults when absent; existing rows are kept.
        contentService.settings();
    }

    private void seedWarehouses() {
        if (warehouseRepository.count() > 0) {
            bengaluru = warehouseRepository.findAll().get(0);
            delhi = warehouseRepository.findAll().stream().skip(1).findFirst().orElse(bengaluru);
            mumbai = warehouseRepository.findAll().stream().skip(2).findFirst().orElse(bengaluru);
            return;
        }
        bengaluru = warehouse("BLR1", "Bengaluru fulfilment centre", "42 Court Road, Indiranagar",
                "Bengaluru", "Karnataka", "560038", "+91-80-4567-8900", 1);
        delhi = warehouse("DEL1", "Delhi NCR fulfilment centre", "B-18 Okhla Industrial Area Phase II",
                "New Delhi", "Delhi", "110020", "+91-11-4567-8900", 2);
        mumbai = warehouse("MUM1", "Mumbai fulfilment centre", "Unit 7, Andheri East Logistics Park",
                "Mumbai", "Maharashtra", "400069", "+91-22-4567-8900", 3);
    }

    private Warehouse warehouse(String code, String name, String address, String city, String state,
                                String pincode, String phone, int priority) {
        Warehouse warehouse = new Warehouse();
        warehouse.setCode(code);
        warehouse.setName(name);
        warehouse.setAddressLine(address);
        warehouse.setCity(city);
        warehouse.setState(state);
        warehouse.setPincode(pincode);
        warehouse.setPhone(phone);
        warehouse.setPriority(priority);
        return warehouseRepository.save(warehouse);
    }

    private void seedPincodes() {
        if (pincodeRepository.count() > 0) {
            return;
        }
        pincode("560001", "Bengaluru", "Karnataka", bengaluru, true, 1, 2);
        pincode("560038", "Bengaluru", "Karnataka", bengaluru, true, 1, 2);
        pincode("110001", "New Delhi", "Delhi", delhi, true, 1, 3);
        pincode("400001", "Mumbai", "Maharashtra", mumbai, true, 1, 3);
        pincode("600001", "Chennai", "Tamil Nadu", bengaluru, true, 2, 4);
        pincode("411001", "Pune", "Maharashtra", mumbai, true, 2, 4);
        pincode("500081", "Hyderabad", "Telangana", bengaluru, true, 2, 4);
        pincode("700001", "Kolkata", "West Bengal", delhi, false, 3, 6);
    }

    private void pincode(String code, String city, String state, Warehouse warehouse, boolean cod,
                         int minDays, int maxDays) {
        DeliveryPincode pincode = new DeliveryPincode();
        pincode.setPincode(code);
        pincode.setCity(city);
        pincode.setState(state);
        pincode.setWarehouse(warehouse);
        pincode.setCodAvailable(cod);
        pincode.setEtaMinDays(minDays);
        pincode.setEtaMaxDays(maxDays);
        pincodeRepository.save(pincode);
    }

    // ------------------------------------------------------------------ users

    private Map<String, User> seedUsers() {
        Map<String, User> users = new LinkedHashMap<>();
        User admin = user("Arjun Mehta", "admin@smashpoint.in", "9000000001", "Admin@12345",
                Set.of(Role.SUPER_ADMIN), true);
        users.put(admin.getEmail(), admin);
        users.put("catalogue@smashpoint.in", user("Kavya Iyer", "catalogue@smashpoint.in",
                "9000000002", "Staff@12345", Set.of(Role.CATALOGUE_MANAGER), true));
        users.put("inventory@smashpoint.in", user("Vikram Singh", "inventory@smashpoint.in",
                "9000000003", "Staff@12345", Set.of(Role.INVENTORY_STAFF), true));
        users.put("support@smashpoint.in", user("Meera Joshi", "support@smashpoint.in",
                "9000000004", "Staff@12345", Set.of(Role.CUSTOMER_SUPPORT), true));
        users.put("marketing@smashpoint.in", user("Aditya Rao", "marketing@smashpoint.in",
                "9000000005", "Staff@12345", Set.of(Role.MARKETING_MANAGER), true));
        users.put("finance@smashpoint.in", user("Sneha Kulkarni", "finance@smashpoint.in",
                "9000000006", "Staff@12345", Set.of(Role.FINANCE), true));
        users.put("grievance@smashpoint.in", user("Ananya Rao", "grievance@smashpoint.in",
                "9000000007", "Staff@12345", Set.of(Role.GRIEVANCE_OFFICER), true));

        User demo = user("Aarav Sharma", "demo@smashpoint.in", "9876543210", "Customer@12345",
                Set.of(Role.CUSTOMER), false);
        demo.setMarketingConsent(true);
        demo.setMarketingConsentAt(Instant.now().minus(40, ChronoUnit.DAYS));
        demo.setConsentSource("seed");
        demo.setPhoneVerified(true);
        demo.setEmailVerified(true);
        userRepository.save(demo);
        users.put(demo.getEmail(), demo);
        address(demo, "Home", "Aarav Sharma", "9876543210", "12, 4th Cross, Indiranagar",
                "Near Stadium Metro", "Bengaluru", "Karnataka", "560038", true, true);

        User priya = user("Priya Nair", "priya@example.com", "9812345678", "Customer@12345",
                Set.of(Role.CUSTOMER), false);
        priya.setEmailVerified(true);
        priya.setPhoneVerified(true);
        userRepository.save(priya);
        users.put(priya.getEmail(), priya);
        address(priya, "Home", "Priya Nair", "9812345678", "22, Hill Road, Bandra West",
                "Flat 5B", "Mumbai", "Maharashtra", "400001", true, false);

        User rohan = user("Rohan Verma", "rohan@example.com", "9911223344", "Customer@12345",
                Set.of(Role.CUSTOMER), false);
        rohan.setEmailVerified(true);
        rohan.setPhoneVerified(true);
        userRepository.save(rohan);
        users.put(rohan.getEmail(), rohan);
        address(rohan, "Home", "Rohan Verma", "9911223344", "B-42, Saket",
                "Ground floor", "New Delhi", "Delhi", "110001", true, false);
        return users;
    }

    private User user(String name, String email, String phone, String password, Set<Role> roles,
                      boolean staff) {
        User existing = userRepository.findByEmailIgnoreCase(email).orElse(null);
        if (existing != null) {
            return existing;
        }
        User user = new User();
        user.setName(name);
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.getRoles().addAll(roles);
        user.setEmailVerified(true);
        user.setPhoneVerified(true);
        user.setTwoFactorEnabled(staff);
        user.setEnabled(true);
        return userRepository.save(user);
    }

    private void address(User user, String label, String name, String phone, String line1, String line2,
                         String city, String state, String pincode, boolean shipping, boolean billing) {
        if (addressRepository.countByUserId(user.getId()) > 0) {
            return;
        }
        Address address = new Address();
        address.setUser(user);
        address.setLabel(label);
        address.setFullName(name);
        address.setPhone(phone);
        address.setLine1(line1);
        address.setLine2(line2);
        address.setCity(city);
        address.setState(state);
        address.setPincode(pincode);
        address.setCountry("India");
        address.setDefaultShipping(shipping);
        address.setDefaultBilling(billing);
        addressRepository.save(address);
    }

    // ------------------------------------------------------------------ catalogue

    private void seedCatalog() {
        if (categoryRepository.count() > 0) {
            productRepository.findAll().forEach(p -> productCache.put(p.getSlug(), p));
            return;
        }
        Category rackets = category("rackets", "Rackets", "Power, control and feel",
                "Badminton rackets for every level, from first rallies to tournament finals. "
                        + "Head-light speed frames, even-balance all-rounders and head-heavy smashers.",
                "#D7FF3F", 12, "9506", 7, 6, 1,
                "7-day returns for unused rackets in original packaging with the cover and tags. "
                        + "Frames are covered by the brand warranty against manufacturing defects. "
                        + "String breakage within 7 days of delivery is covered once.",
                "Racket length: 665–675 mm. Grip sizes G4 (89 mm), G5 (83 mm), G6 (78 mm). "
                        + "Weights: 3U (85–89 g), 4U (80–84 g), 5U (75–79 g). Balance is measured "
                        + "without strings and grip.");
        Map<String, AttributeDefinition> racketAttrs = racketAttributes(rackets);

        Category shuttlecocks = category("shuttlecocks", "Shuttlecocks", "Match-ready flights",
                "Feather and nylon shuttlecocks selected for consistent flight, durability and value. "
                        + "Speed options for sea-level and high-altitude courts.",
                "#FFD84D", 12, "9506", 7, 0, 2,
                "Unopened boxes can be returned within 7 days. Opened boxes are non-returnable "
                        + "for hygiene and quality reasons unless the shuttlecock is defective.",
                "Shuttle speeds follow BWF guidance: 75 (slow), 76 (medium slow), 77 (medium), "
                        + "78 (fast). Choose 77 for most Indian sea-level courts.");
        Map<String, AttributeDefinition> shuttleAttrs = shuttlecockAttributes(shuttlecocks);

        Category shoes = category("shoes", "Court shoes", "Grip that trusts you",
                "Badminton shoes engineered for court grip, cushioning and lateral stability. "
                        + "Sizes and widths for men, women and junior players.",
                "#7CE7FF", 18, "6404", 10, 3, 3,
                "Unworn shoes in the original box can be returned within 10 days. Shoes worn on "
                        + "court or outdoors cannot be returned unless there is a manufacturing defect.",
                "Measure your foot in the evening and add 5–8 mm of toe room. Court shoes should "
                        + "fit snugly at the heel with a thumb-width at the toe. Sizes shown are UK.");
        Map<String, AttributeDefinition> shoeAttrs = shoeAttributes(shoes);

        Category bags = category("kit-bags", "Kit bags", "Carry everything",
                "Racket bags and duffels with padded compartments, ventilation and durable zips. "
                        + "From a two-racket practice bag to a nine-racket tournament trolley.",
                "#FF9E7A", 18, "4202", 7, 6, 4,
                "Bags can be returned within 7 days if unused and with all tags. Manufacturing "
                        + "defects in zips, stitching and frame are covered by a 6-month warranty.",
                "Capacity is measured in rackets. Check the compartment layout for shoes, "
                        + "shuttles, bottles and personal items.");
        Map<String, AttributeDefinition> bagAttrs = bagAttributes(bags);

        int index = 0;
        for (ProductSpec spec : catalogue()) {
            Map<String, AttributeDefinition> definitions = switch (spec.category()) {
                case "rackets" -> racketAttrs;
                case "shuttlecocks" -> shuttleAttrs;
                case "shoes" -> shoeAttrs;
                default -> bagAttrs;
            };
            Category category = switch (spec.category()) {
                case "rackets" -> rackets;
                case "shuttlecocks" -> shuttlecocks;
                case "shoes" -> shoes;
                default -> bags;
            };
            createProduct(category, definitions, spec, index++);
        }
    }

    private Category category(String slug, String name, String tagline, String description,
                              String accent, int taxRate, String hsn, int returnDays, int warranty,
                              int order, String returnPolicy, String sizeChart) {
        Category category = new Category();
        category.setSlug(slug);
        category.setName(name);
        category.setTagline(tagline);
        category.setDescription(description);
        category.setAccentColor(accent);
        category.setTaxRate(taxRate);
        category.setHsnCode(hsn);
        category.setReturnWindowDays(returnDays);
        category.setWarrantyMonths(warranty);
        category.setDisplayOrder(order);
        category.setReturnPolicy(returnPolicy);
        category.setSizeChart(sizeChart);
        category.setMetaTitle(name + " online in India | SmashPoint");
        category.setMetaDescription(tagline + ". " + description);
        return categoryRepository.save(category);
    }

    private Map<String, AttributeDefinition> racketAttributes(Category category) {
        Map<String, AttributeDefinition> map = new LinkedHashMap<>();
        attr(map, category, "balance", "Balance", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Head Heavy", "Even Balance", "Head Light"), true, true, true, 1,
                "Head-heavy adds power, head-light adds speed, even balance blends both.");
        attr(map, category, "weight-class", "Weight class", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("3U (85-89g)", "4U (80-84g)", "5U (75-79g)"), true, true, true, 2,
                "Lower weight classes are faster; heavier classes carry more momentum.");
        attr(map, category, "flex", "Shaft flex", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Stiff", "Medium", "Flexible"), true, true, true, 3,
                "Stiff shafts reward fast swings; flexible shafts help generate power.");
        attr(map, category, "player-level", "Player level", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Beginner", "Intermediate", "Advanced"), true, true, true, 4, null);
        attr(map, category, "frame-material", "Frame material",
                AttributeType.TEXT,
                AttributeScope.PRODUCT, null, List.of(), false, true, false, 5,
                null);
        attr(map, category, "grip-size", "Grip size", AttributeType.ENUM,
                AttributeScope.VARIANT, null, List.of("G4", "G5", "G6"),
                false, true, true, 6, "G5 is the most common grip size for adult players.");
        return map;
    }

    private Map<String, AttributeDefinition> shuttlecockAttributes(Category category) {
        Map<String, AttributeDefinition> map = new LinkedHashMap<>();
        attr(map, category, "feather-type", "Shuttle type", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Natural feather", "Synthetic feather", "Nylon"), true, true, true, 1, null);
        attr(map, category, "speed", "Speed", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("75", "76", "77", "78"), true, true, true, 2,
                "Pick 77 for most Indian sea-level courts.");
        attr(map, category, "cork-type", "Cork", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Natural cork", "Composite cork", "Foam"), false, true, false, 3, null);
        attr(map, category, "pack-size", "Pack size", AttributeType.ENUM,
                AttributeScope.VARIANT, null, List.of("3", "6", "10", "12"),
                false, true, true, 4, "Number of shuttlecocks in the box.");
        return map;
    }

    private Map<String, AttributeDefinition> shoeAttributes(Category category) {
        Map<String, AttributeDefinition> map = new LinkedHashMap<>();
        attr(map, category, "gender", "Gender", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Men", "Women", "Unisex", "Kids"), true, true, true, 1, null);
        attr(map, category, "court-type", "Court", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Indoor", "Outdoor", "All court"), true, true, true, 2, null);
        attr(map, category, "cushioning", "Cushioning", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Low", "Medium", "High"), true, true, false, 3, null);
        attr(map, category, "upper-material", "Upper material",
                AttributeType.TEXT,
                AttributeScope.PRODUCT, null, List.of(), false, true, false, 4,
                null);
        attr(map, category, "size", "Size (UK)", AttributeType.ENUM,
                AttributeScope.VARIANT, null, List.of("UK 3", "UK 4", "UK 5",
                        "UK 6", "UK 7", "UK 8", "UK 9", "UK 10", "UK 11"),
                false, true, true, 5, null);
        return map;
    }

    private Map<String, AttributeDefinition> bagAttributes(Category category) {
        Map<String, AttributeDefinition> map = new LinkedHashMap<>();
        attr(map, category, "capacity", "Capacity", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("2 rackets", "3 rackets", "6 rackets", "9 rackets"), true, true, true, 1, null);
        attr(map, category, "bag-material", "Material", AttributeType.ENUM,
                AttributeScope.PRODUCT, null,
                List.of("Polyester", "Nylon", "PU leather"), true, true, true, 2, null);
        attr(map, category, "compartments", "Compartments",
                AttributeType.NUMBER,
                AttributeScope.PRODUCT, null, List.of(), true, true, false, 3,
                null);
        attr(map, category, "wheels", "Wheels", AttributeType.BOOLEAN,
                AttributeScope.PRODUCT, null, List.of(), true, true, false, 4,
                null);
        attr(map, category, "color", "Colour", AttributeType.ENUM,
                AttributeScope.VARIANT, null,
                List.of("Black", "Lime", "Navy", "Grey", "Teal"), true, true, true, 5, null);
        return map;
    }

    private void attr(Map<String, AttributeDefinition> map, Category category, String key, String label,
                      AttributeType type, AttributeScope scope,
                      String unit, List<String> options, boolean filterable, boolean comparable,
                      boolean required, int order, String help) {
        AttributeDefinition definition = new AttributeDefinition();
        definition.setCategory(category);
        definition.setKey(key);
        definition.setLabel(label);
        definition.setDataType(type);
        definition.setScope(scope);
        definition.setUnit(unit);
        definition.setOptions(new ArrayList<>(options));
        definition.setFilterable(filterable);
        definition.setComparable(comparable);
        definition.setRequired(required);
        definition.setDisplayOrder(order);
        definition.setHelpText(help);
        attributeRepository.save(definition);
        map.put(key, definition);
    }

    private record VariantSpec(String sku, long mrp, long price, Integer weightGrams,
                               Map<String, String> options) {
    }

    private record ProductSpec(
            String category, String name, String slug, String brand, String description,
            List<String> highlights, Map<String, String> attributes, boolean featured,
            boolean bestSeller, List<VariantSpec> variants
    ) {
    }

    private List<ProductSpec> catalogue() {
        return List.of(
                new ProductSpec("rackets", "AeroSmash Carbon 900", "aerosmash-carbon-900",
                        "SmashPoint Pro",
                        "Our flagship attacking frame. A full carbon T800 shaft and head-heavy "
                                + "aerodynamic head help you hit steeper smashes without losing control. "
                                + "Built for advanced singles and doubles players who dictate rallies.",
                        List.of("Full T800 carbon frame", "Head-heavy attacking balance",
                                "Stiff shaft for fast swings", "Max tension 30 lbs",
                                "Premium full cover included"),
                        map("balance", "Head Heavy", "weight-class", "3U (85-89g)", "flex", "Stiff",
                                "player-level", "Advanced", "frame-material", "T800 carbon"),
                        true, true,
                        List.of(variant("SP-RKT-A900-3UG5", 2_399_900, 1_899_900, 88,
                                        map("grip-size", "G5")),
                                variant("SP-RKT-A900-4UG5", 2_399_900, 1_899_900, 83,
                                        map("grip-size", "G5")))),
                new ProductSpec("rackets", "Volt Strike 500", "volt-strike-500", "SmashPoint",
                        "The all-rounder that does everything well. An even-balance frame with a "
                                + "medium-stiff shaft gives you easy clears, sharp drops and enough "
                                + "power for the back-court smash. A brilliant upgrade for club players.",
                        List.of("Even-balance all-round frame", "Medium-stiff shaft",
                                "Isometric head for a larger sweet spot", "Max tension 28 lbs",
                                "Full cover included"),
                        map("balance", "Even Balance", "weight-class", "4U (80-84g)", "flex", "Medium",
                                "player-level", "Intermediate", "frame-material", "Graphite composite"),
                        false, true,
                        List.of(variant("SP-RKT-V500-4UG5", 1_099_900, 849_900, 83,
                                        map("grip-size", "G5")),
                                variant("SP-RKT-V500-4UG6", 1_099_900, 849_900, 83,
                                        map("grip-size", "G6")))),
                new ProductSpec("rackets", "Rookie Rally 200", "rookie-rally-200", "SmashPoint Play",
                        "A light, forgiving racket for your first season. The head-light balance and "
                                + "flexible shaft make it easy to learn the correct technique without "
                                + "straining your arm. Comes pre-strung and ready to play.",
                        List.of("Head-light and easy to swing", "Flexible shaft for beginners",
                                "Pre-strung at 24 lbs", "Durable graphite frame",
                                "Ideal for school and academy players"),
                        map("balance", "Head Light", "weight-class", "5U (75-79g)", "flex", "Flexible",
                                "player-level", "Beginner", "frame-material", "Carbon graphite"),
                        false, false,
                        List.of(variant("SP-RKT-R200-5UG5", 499_900, 349_900, 78,
                                        map("grip-size", "G5")),
                                variant("SP-RKT-R200-5UG6", 499_900, 349_900, 78,
                                        map("grip-size", "G6")))),
                new ProductSpec("shuttlecocks", "FeatherFlight Pro 77", "featherflight-pro-77",
                        "SmashPoint",
                        "Grade-A duck feather shuttlecocks for match play. Consistent flight, a "
                                + "crisp feel and a durable natural cork base. The 77 speed suits most "
                                + "Indian sea-level courts and halls.",
                        List.of("Grade-A duck feather", "Natural cork base", "Speed 77 (medium)",
                                "Consistent flight", "Used by academy tournament players"),
                        map("feather-type", "Natural feather", "speed", "77", "cork-type", "Natural cork"),
                        true, true,
                        List.of(variant("SP-SHT-FF77-12", 229_900, 189_900, 30,
                                        map("pack-size", "12")),
                                variant("SP-SHT-FF77-6", 229_900, 189_900, 30,
                                        map("pack-size", "6")))),
                new ProductSpec("shuttlecocks", "NylonStorm Club 76", "nylonstorm-club-76",
                        "SmashPoint Play",
                        "The practice workhorse. Nylon skirts survive mishits and long drills, while "
                                + "the composite cork keeps flight predictable. A smart choice for "
                                + "clubs, schools and weekend groups.",
                        List.of("Long-lasting nylon skirt", "Composite cork base",
                                "Speed 76 for training", "Great for beginners",
                                "Pack of 6 or 12"),
                        map("feather-type", "Nylon", "speed", "76", "cork-type", "Composite cork"),
                        false, false,
                        List.of(variant("SP-SHT-NS76-6", 119_900, 89_900, 40,
                                        map("pack-size", "6")),
                                variant("SP-SHT-NS76-12", 119_900, 89_900, 40,
                                        map("pack-size", "12")))),
                new ProductSpec("shuttlecocks", "AeroTrainer Practice 75", "aerotrainer-practice-75",
                        "SmashPoint Play",
                        "Synthetic feather shuttles with a slow 75 speed for warm-ups, coaching and "
                                + "high-altitude courts. A pack of 10 keeps the whole group supplied.",
                        List.of("Synthetic feather skirt", "Speed 75 (slow)",
                                "Pack of 10", "Stable flight for drills", "Indoor and outdoor use"),
                        map("feather-type", "Synthetic feather", "speed", "75", "cork-type", "Foam"),
                        false, false,
                        List.of(variant("SP-SHT-AT75-10", 89_900, 64_900, 45,
                                map("pack-size", "10")))),
                new ProductSpec("shoes", "CourtPulse Pro", "courtpulse-pro", "SmashPoint",
                        "A tournament-grade court shoe with a grippy non-marking outsole, a stable "
                                + "heel counter and responsive cushioning. The breathable upper keeps "
                                + "your feet cool through long three-game matches.",
                        List.of("Non-marking gum outsole", "High-rebound midsole",
                                "TPU lateral stability cage", "Breathable mesh upper",
                                "Removable cushioned insole"),
                        map("gender", "Unisex", "court-type", "Indoor", "cushioning", "High",
                                "upper-material", "Engineered mesh"),
                        true, true,
                        shoeVariants("SP-SHOE-CPP", 1_149_900, 899_900, "UK 6", "UK 7", "UK 8",
                                "UK 9", "UK 10", "UK 11")),
                new ProductSpec("shoes", "GripMaster Lite", "gripmaster-lite", "SmashPoint",
                        "A light, flexible court shoe for weekly club games. The low-profile sole "
                                + "keeps you close to the court for quick changes of direction, while "
                                + "the padded collar locks the heel in place.",
                        List.of("Low-profile court grip", "Lightweight mesh upper",
                                "Padded heel collar", "All-court outsole",
                                "Great value for club players"),
                        map("gender", "Unisex", "court-type", "All court", "cushioning", "Medium",
                                "upper-material", "Mesh and synthetic"),
                        false, false,
                        shoeVariants("SP-SHOE-GML", 649_900, 499_900, "UK 6", "UK 7", "UK 8",
                                "UK 9", "UK 10", "UK 11")),
                new ProductSpec("shoes", "JumpStart Junior", "jumpstart-junior", "SmashPoint Play",
                        "A supportive junior shoe for academy sessions and school tournaments. "
                                + "The wider toe box and soft cushioning look after growing feet, "
                                + "while the grippy sole helps young players move confidently.",
                        List.of("Junior-specific fit", "Soft EVA cushioning",
                                "Durable non-marking sole", "Easy hook-and-loop strap",
                                "Sizes UK 3–6"),
                        map("gender", "Kids", "court-type", "Indoor", "cushioning", "Medium",
                                "upper-material", "Mesh"),
                        false, false,
                        shoeVariants("SP-SHOE-JSJ", 329_900, 249_900, "UK 3", "UK 4", "UK 5", "UK 6")),
                new ProductSpec("kit-bags", "TourPro 6R Bag", "tourpro-6r-bag", "SmashPoint",
                        "A tournament-ready six-racket bag with two padded racket compartments, a "
                                + "ventilated shoe pocket and a separate accessories section. The "
                                + "reinforced base and chunky zips are built for travel.",
                        List.of("Holds up to 6 rackets", "Ventilated shoe pocket",
                                "Padded shoulder strap", "Reinforced base", "Three main compartments"),
                        map("capacity", "6 rackets", "bag-material", "Polyester", "compartments", "3",
                                "wheels", "false"),
                        true, true,
                        List.of(bagVariant("SP-BAG-TP6-BLK", 699_900, 499_900, "Black"),
                                bagVariant("SP-BAG-TP6-LIM", 699_900, 499_900, "Lime"))),
                new ProductSpec("kit-bags", "MatchDay Duffel", "matchday-duffel", "SmashPoint",
                        "A compact duffel for club nights. Fits three rackets, a pair of shoes, a "
                                + "bottle and a change of clothes without feeling bulky on the commute.",
                        List.of("Holds up to 3 rackets", "Separate shoe compartment",
                                "Adjustable shoulder strap", "Two external pockets",
                                "Water-resistant base"),
                        map("capacity", "3 rackets", "bag-material", "Nylon", "compartments", "2",
                                "wheels", "false"),
                        false, false,
                        List.of(bagVariant("SP-BAG-MDD-BLK", 399_900, 299_900, "Black"),
                                bagVariant("SP-BAG-MDD-NVY", 399_900, 299_900, "Navy"))),
                new ProductSpec("kit-bags", "Rookie Kit Pack", "rookie-kit-pack", "SmashPoint Play",
                        "A simple, cheerful bag for young players. Two racket sleeves, a front pocket "
                                + "for shuttles and a bottle holder — everything a beginner needs for "
                                + "practice day.",
                        List.of("Holds up to 2 rackets", "Lightweight and easy to carry",
                                "Front shuttle pocket", "Bottle holder", "Reflective zip pulls"),
                        map("capacity", "2 rackets", "bag-material", "Polyester", "compartments", "1",
                                "wheels", "false"),
                        false, false,
                        List.of(bagVariant("SP-BAG-RKP-LIM", 179_900, 129_900, "Lime"),
                                bagVariant("SP-BAG-RKP-GRY", 179_900, 129_900, "Grey"))));
    }

    private VariantSpec variant(String sku, long mrp, long price, Integer weight,
                                Map<String, String> options) {
        return new VariantSpec(sku, mrp, price, weight, options);
    }

    private List<VariantSpec> shoeVariants(String prefix, long mrp, long price, String... sizes) {
        List<VariantSpec> variants = new ArrayList<>();
        for (String size : sizes) {
            String key = size.replace("UK ", "UK");
            variants.add(new VariantSpec(prefix + "-" + key, mrp, price, 300,
                    map("size", size)));
        }
        return variants;
    }

    private VariantSpec bagVariant(String sku, long mrp, long price, String colour) {
        return new VariantSpec(sku, mrp, price, 800, map("color", colour));
    }

    private void createProduct(Category category, Map<String, AttributeDefinition> definitions,
                               ProductSpec spec, int index) {
        Product product = new Product();
        product.setCategory(category);
        product.setName(spec.name());
        product.setSlug(spec.slug());
        product.setBrand(spec.brand());
        product.setDescription(spec.description());
        product.setHighlights(new ArrayList<>(spec.highlights()));
        product.setCountryOfOrigin("India");
        product.setHsnCode(category.getHsnCode());
        product.setNetQuantity(spec.category().equals("shuttlecocks") ? "1 box" : "1 piece");
        product.setPackagedBy("SmashPoint Sports Private Limited, Bengaluru 560038");
        product.setMarketedBy("SmashPoint Sports Private Limited, Bengaluru 560038");
        product.setConsumerCare("care@smashpoint.in · +91-80-4567-8900");
        product.setFeatured(spec.featured());
        product.setBestSeller(spec.bestSeller());
        product.setActive(true);
        product.setMetaTitle(spec.name() + " | Buy online at SmashPoint");
        product.setMetaDescription(spec.description().length() > 480
                ? spec.description().substring(0, 480) : spec.description());
        for (Map.Entry<String, String> entry : spec.attributes().entrySet()) {
            AttributeDefinition definition = definitions.get(entry.getKey());
            if (definition == null) {
                continue;
            }
            ProductAttributeValue value = new ProductAttributeValue();
            value.setProduct(product);
            value.setAttribute(definition);
            value.setValue(entry.getValue());
            product.getAttributeValues().add(value);
        }
        int variantIndex = 0;
        for (VariantSpec variantSpec : spec.variants()) {
            ProductVariant variant = new ProductVariant();
            variant.setProduct(product);
            variant.setSku(variantSpec.sku());
            variant.setMrp(variantSpec.mrp());
            variant.setPrice(variantSpec.price());
            variant.setBasePrice(variantSpec.price());
            variant.setWeightGrams(variantSpec.weightGrams());
            variant.setActive(true);
            for (Map.Entry<String, String> entry : variantSpec.options().entrySet()) {
                AttributeDefinition definition = definitions.get(entry.getKey());
                if (definition == null) {
                    continue;
                }
                VariantAttributeValue value = new VariantAttributeValue();
                value.setVariant(variant);
                value.setAttribute(definition);
                value.setValue(entry.getValue());
                variant.getOptionValues().add(value);
            }
            product.getVariants().add(variant);
            variantIndex++;
        }
        productRepository.save(product);
        productCache.put(product.getSlug(), product);

        variantIndex = 0;
        for (ProductVariant variant : new ArrayList<>(product.getVariants())) {
            int primary = 18 + Math.floorMod(index * 13 + variantIndex * 7, 28);
            int secondary = 6 + Math.floorMod(index * 5 + variantIndex * 3, 11);
            int tertiary = 3 + Math.floorMod(index * 3 + variantIndex, 8);
            if (variant.getSku().equals("SP-SHT-NS76-6")) {
                primary = 2;
                secondary = 0;
                tertiary = 0;
            }
            if (variant.getSku().equals("SP-SHOE-JSJ-UK6")) {
                primary = 0;
                secondary = 0;
                tertiary = 0;
            }
            if (variant.getSku().contains("A900")) {
                primary = 12;
                secondary = 5;
                tertiary = 3;
            }
            if (primary > 0) {
                inventoryService.seedStock(variant, bengaluru, primary);
            }
            if (secondary > 0) {
                inventoryService.seedStock(variant, delhi, secondary);
            }
            if (tertiary > 0) {
                inventoryService.seedStock(variant, mumbai, tertiary);
            }
            variantIndex++;
        }
    }

    private Map<String, String> map(String... values) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i + 1 < values.length; i += 2) {
            map.put(values[i], values[i + 1]);
        }
        return map;
    }

    // ------------------------------------------------------------------ marketing & content

    private void seedCoupons() {
        if (couponRepository.count() > 0) {
            return;
        }
        coupon("WELCOME10", "10% off your first order", DiscountType.PERCENT, 10, 50_000,
                149_900, true, true, 1, true, false,
                "10% off up to Rs. 500 on your first order over Rs. 1,499. One use per customer.");
        coupon("SMASH500", "Flat Rs. 500 off", DiscountType.FLAT, 50_000, 0,
                499_900, true, false, 0, false, false,
                "Flat Rs. 500 off on orders over Rs. 4,999.");
        coupon("FREESHIP", "Free delivery", DiscountType.FREE_SHIPPING, 0, 0,
                99_900, true, true, 0, true, true,
                "Free standard delivery on orders over Rs. 999.");
        Category shuttle = categoryRepository.findBySlug("shuttlecocks").orElse(null);
        Coupon shuttleCoupon = coupon("SHUTTLE15", "15% off shuttlecocks",
                DiscountType.PERCENT, 15, 30_000, 99_900, true, true, 2, false, false,
                "15% off up to Rs. 300 on shuttlecocks over Rs. 999.");
        if (shuttle != null) {
            shuttleCoupon.setCategoryIds(new ArrayList<>(List.of(shuttle.getId())));
            couponRepository.save(shuttleCoupon);
        }
    }

    private Coupon coupon(String code, String title, DiscountType type, long value,
                          long maxDiscount, long minOrder, boolean active, boolean publicOffer,
                          int perCustomer, boolean firstOrder, boolean freeShipping, String terms) {
        Coupon coupon = new Coupon();
        coupon.setCode(code);
        coupon.setTitle(title);
        coupon.setDescription(terms);
        coupon.setType(type);
        coupon.setValue(value);
        coupon.setMaxDiscount(maxDiscount);
        coupon.setMinOrderValue(minOrder);
        coupon.setActive(active);
        coupon.setPublicOffer(publicOffer);
        coupon.setPerCustomerLimit(perCustomer);
        coupon.setFirstOrderOnly(firstOrder);
        coupon.setFreeShipping(freeShipping);
        coupon.setTerms(terms);
        coupon.setStartsAt(Instant.now().minus(30, ChronoUnit.DAYS));
        coupon.setEndsAt(Instant.now().plus(180, ChronoUnit.DAYS));
        return couponRepository.save(coupon);
    }

    private void seedBanners() {
        if (bannerRepository.count() > 0) {
            return;
        }
        banner("The season starts here", "Up to 30% off rackets, shoes and kit bags.",
                "Shop the drop", "/products", "lime", 1, true, false);
        banner("AeroSmash Carbon 900", "Tournament power, engineered for Indian courts.",
                "Explore flagship", "/product/aerosmash-carbon-900", "ink", 2, true, false);
        banner("Free delivery over Rs. 1,499", "Fresh feather shuttles and court gear at your door.",
                "Shop shuttlecocks", "/category/shuttlecocks", "coral", 3, true, true);
    }

    private void banner(String title, String subtitle, String cta, String target, String theme,
                        int position, boolean active, boolean publicOffer) {
        Banner banner = new Banner();
        banner.setTitle(title);
        banner.setSubtitle(subtitle);
        banner.setCtaLabel(cta);
        banner.setTargetUrl(target);
        banner.setTheme(theme);
        banner.setPosition(position);
        banner.setActive(active);
        banner.setPublicOffer(publicOffer);
        bannerRepository.save(banner);
    }

    private void seedPages() {
        if (pageRepository.count() > 0) {
            return;
        }
        page("about", "About SmashPoint", 1,
                """
                SmashPoint is a Bengaluru-based badminton specialist. We started with a simple idea:
                Indian players deserve honest advice, genuine gear and fast delivery at fair prices.

                We stock four things and do them well — rackets, shuttlecocks, court shoes and kit
                bags. Every product is sourced from authorised brands or made by our own team, and
                every listing carries the information you need: weight, balance, flex, sizes, HSN,
                country of origin, warranty and returns.

                Our support team plays the game. Ask us for a racket recommendation and we will ask
                about your level, swing speed and budget before we suggest anything.

                Registered office: 42, Court Road, Indiranagar, Bengaluru 560038, Karnataka.
                CIN: U36900KA2024PTC000000. GSTIN: 29ABCDE1234F1Z5.
                """);
        page("contact-us", "Contact us", 2,
                """
                Customer care
                Email: care@smashpoint.in
                Phone / WhatsApp: +91-80-4567-8900
                Hours: Monday to Saturday, 9:30 am to 7:00 pm IST

                Registered office
                42, Court Road, Indiranagar, Bengaluru 560038, Karnataka, India

                Grievance officer
                Ms. Ananya Rao
                Email: grievance@smashpoint.in
                Phone: +91-80-4567-8900
                Address: Grievance Cell, 42 Court Road, Indiranagar, Bengaluru 560038
                Acknowledgement: within 48 hours. Resolution target: 30 days.

                For order-specific help, keep your order number ready. You can also raise a
                complaint from the Help section of your account and track it with the ticket number.
                """);
        page("faq", "Frequently asked questions", 3,
                """
                How soon will my order ship?
                In-stock orders are picked within 24–48 hours. Metro deliveries usually arrive in
                2–4 working days; other serviceable PIN codes take 3–6 working days.

                How do I know if a product is genuine?
                We buy from authorised distributors or directly from the brand. Every invoice carries
                the seller GSTIN, HSN code and product details. Brand warranty applies where listed.

                Which payment methods do you accept?
                UPI, credit and debit cards, netbanking, wallets and cash on delivery (up to Rs.
                20,000 and subject to PIN code serviceability).

                Can I change my delivery address after ordering?
                Contact support before the order is packed. Once shipped, the address cannot change.

                How do returns work?
                Eligible unused products can be returned within the window shown on the product page.
                Raise a return from Orders, choose a refund or exchange, and we will arrange a pickup.
                Refunds go back to the original payment method within 5–7 business days of quality
                checks. COD refunds are made by bank transfer.

                What if my product arrives damaged?
                Raise a complaint within 48 hours with photos. We will arrange a replacement or a
                full refund, including delivery charges.

                Do you charge for delivery?
                Standard delivery is free over Rs. 1,499. Below that, a flat Rs. 79 applies. COD adds
                Rs. 49.
                """);
        page("shipping-policy", "Shipping policy", 4,
                """
                Serviceability
                We ship to serviceable PIN codes listed on the product and checkout pages. Enter your
                PIN code to see the delivery estimate and COD availability before paying.

                Dispatch and delivery
                Orders are dispatched within 24–48 hours of confirmation. Delivery estimates are 1–6
                working days depending on the PIN code and warehouse. Deliveries are attempted on
                business days; couriers call before arrival.

                Shipping charges
                Free standard delivery on prepaid orders over Rs. 1,499. Orders below that pay a flat
                Rs. 79. COD orders carry a Rs. 49 handling fee. Remote PIN codes may have a longer
                estimate but no hidden charges are added after checkout.

                Tracking
                Every order gets a tracking link by email and SMS once the shipment is picked up. You
                can also track it from Orders or the guest order tracking page using your order number
                and email/mobile.

                Failed delivery
                Couriers attempt delivery up to three times. If an order is returned to us, we will
                contact you to arrange a re-ship or refund. COD orders refused at delivery may attract
                a return-shipping charge.
                """);
        page("returns-refunds-policy", "Returns, exchanges and refunds", 5,
                """
                Return window
                The return window is shown on each product page and starts on the delivery date. It
                is typically 7 days for rackets, shuttlecocks and kit bags, and 10 days for shoes.

                Eligibility
                Products must be unused, unwashed and returned with original tags, packaging, covers,
                freebies and invoice. Opened shuttlecock boxes, used shoes and customised items are
                not returnable unless defective. Rackets with broken strings from play are not
                manufacturing defects.

                How to return
                Open Orders > Select item > Return or exchange. Choose a reason, upload photos if the
                item is damaged, and select refund or exchange. We review requests within 48 hours and
                arrange a pickup for approved returns.

                Refunds
                After the item passes quality checks, refunds are initiated to the original payment
                method. Banks typically take 5–7 business days. COD refunds are made by bank transfer
                to the account details you provide. Shipping and COD fees are refunded only when the
                entire order is returned or the fault is ours.

                Exchanges
                Exchanges are subject to stock. If your size is unavailable, we will offer a refund.
                Replacement orders are zero-value and ship after we receive the original item.

                Statutory rights
                Nothing in this policy limits your rights under the Consumer Protection Act, 2019 or
                the Consumer Protection (E-Commerce) Rules, 2020.
                """);
        page("privacy-policy", "Privacy policy", 6,
                """
                What we collect
                We collect the information needed to fulfil your order and run your account: name,
                email, mobile number, addresses, order history, payment status (never full card
                details), device information and consent preferences.

                How we use it
                To process orders, deliver, provide warranty and returns, prevent fraud, comply with
                tax and consumer-protection law, and — only with your consent — send marketing.

                Consent
                Marketing consent is optional and can be withdrawn at any time from Account >
                Preferences or by writing to privacy@smashpoint.in. Withdrawing consent does not
                affect order-related messages.

                Sharing
                We share the minimum necessary data with payment providers, couriers, GST filing
                systems and support tools under contractual safeguards. We never sell personal data.

                Security
                Passwords are stored using BCrypt. Access to admin data is role-based and audited.
                Payment credentials are handled by PCI-DSS compliant payment partners.

                Your rights
                Under the Digital Personal Data Protection Act, 2023 you can access, correct, export
                or delete your data. Use Account > Privacy or email privacy@smashpoint.in. We respond
                within 30 days. Some records are retained for statutory periods (for example, GST
                invoices for eight years).

                Cookies and analytics
                Essential cookies keep your cart and session working. Analytics cookies are used only
                with consent and can be disabled in Preferences.
                """);
        page("terms-of-use", "Terms of use", 7,
                """
                These terms govern your use of smashpoint.in and the SmashPoint mobile app.

                Accounts
                You must be at least 18 to create an account. Keep your password confidential and tell
                us immediately if you suspect misuse. You are responsible for activity on your account.

                Orders and pricing
                Prices are in Indian Rupees and include GST unless stated otherwise. We reserve the
                right to cancel an order if a listing has a manifest error, stock is unavailable or
                payment fails. You will be notified and any amount paid will be refunded.

                Payments
                Prepaid payments are processed by authorised payment partners. COD is available on
                eligible PIN codes up to Rs. 20,000. The order is confirmed only after payment
                authorisation or COD verification.

                Acceptable use
                Do not scrape, abuse, reverse engineer, upload malicious code, post unlawful reviews
                or misuse returns. We may suspend accounts involved in fraud or abuse.

                Intellectual property
                SmashPoint names, logos, product copy and photography are owned by SmashPoint Sports
                Private Limited or its licensors. You may not use them without written permission.

                Liability
                Our liability for any order is limited to the amount paid for that order, except where
                the law provides otherwise. Nothing here excludes liability for fraud or death/personal
                injury caused by negligence.

                Governing law
                These terms are governed by Indian law. Courts in Bengaluru have exclusive
                jurisdiction, subject to consumer-forum rights.
                """);
        page("grievance-redressal", "Grievance redressal", 8,
                """
                We take complaints seriously. If something goes wrong, tell us and we will fix it.

                Grievance Officer
                Ms. Ananya Rao
                Email: grievance@smashpoint.in
                Phone: +91-80-4567-8900
                Address: Grievance Cell, 42 Court Road, Indiranagar, Bengaluru 560038

                How to complain
                Raise a complaint from Help > Complaints in your account, or email us with your order
                number, contact details and a description of the issue. You can attach up to eight
                photos. You will receive a ticket number immediately.

                Our promise
                We acknowledge every complaint within 48 hours and aim to resolve it within 30 days.
                If we miss the acknowledgement SLA, the ticket is automatically escalated to the
                Grievance Officer. You can reply on the ticket, reopen a resolved case if you are not
                satisfied, and rate the resolution.

                Escalation
                If you are unhappy with the outcome, ask for escalation to the Grievance Officer. You
                can also contact the National Consumer Helpline at https://consumerhelpline.gov.in/ or
                file a case with the appropriate consumer commission.
                """);
        page("dark-pattern-audit", "Dark pattern compliance audit", 9,
                """
                SmashPoint publishes an annual dark-pattern audit in line with the Guidelines for
                Prevention and Regulation of Dark Patterns (2023).

                Audit year: 2026
                Assessed surfaces: product listings, cart, checkout, offers, account deletion,
                subscriptions and support flows.

                Practices confirmed absent
                • False urgency or fake countdown timers
                • Drip pricing or fees revealed after payment initiation
                • Pre-ticked consent boxes
                • Forced continuity or hidden subscriptions
                • Confirmshaming on cart, cancellation or account deletion
                • Disguised ads or fake reviews
                • Difficult-to-find cancellation or return controls

                Controls in place
                • All-inclusive prices with GST and delivery shown before payment
                • Explicit, unticked consent for marketing and analytics
                • One-click account deletion and data export
                • Transparent return/refund policy linked at checkout
                • Review moderation with verified-purchase labels
                • Complaint SLA with automatic escalation

                Report a concern: grievance@smashpoint.in
                """);
        page("accessibility", "Accessibility statement", 10,
                """
                SmashPoint aims to meet WCAG 2.1 AA on the web and follow platform accessibility
                guidance on iOS and Android.

                We support keyboard navigation, visible focus states, labelled form controls, scalable
                text, reduced-motion preferences, colour contrast targets and screen-reader-friendly
                product information.

                Found a barrier? Email care@smashpoint.in with the page and the assistive technology
                you use. We aim to respond within 5 working days.
                """);
    }

    private void page(String slug, String title, int order, String content) {
        CmsPage page = new CmsPage();
        page.setSlug(slug);
        page.setTitle(title);
        page.setContent(content.strip());
        page.setSeoTitle(title + " | SmashPoint");
        page.setSeoDescription("SmashPoint " + title.toLowerCase(Locale.ROOT) + ".");
        page.setDisplayOrder(order);
        page.setPublished(true);
        page.setShowInFooter(true);
        page.setEffectiveDate("1 December 2026");
        pageRepository.save(page);
    }

    // ------------------------------------------------------------------ orders, reviews

    private record ItemSpec(String slug, int variantIndex, int quantity) {
    }

    private record OrderSpec(String email, OrderStatus status, PaymentMethod method, int daysAgo,
                             List<ItemSpec> items) {
    }

    private void seedOrdersAndReviews(Map<String, User> users) {
        if (orderRepository.count() > 0) {
            return;
        }
        User demo = users.get("demo@smashpoint.in");
        User priya = users.get("priya@example.com");
        User rohan = users.get("rohan@example.com");
        if (demo == null || priya == null || rohan == null || productCache.isEmpty()) {
            return;
        }
        List<OrderSpec> specs = List.of(
                new OrderSpec("demo@smashpoint.in", OrderStatus.DELIVERED, PaymentMethod.UPI, 24,
                        List.of(new ItemSpec("aerosmash-carbon-900", 0, 1),
                                new ItemSpec("featherflight-pro-77", 0, 1))),
                new OrderSpec("priya@example.com", OrderStatus.DELIVERED, PaymentMethod.CARD, 18,
                        List.of(new ItemSpec("courtpulse-pro", 1, 1))),
                new OrderSpec("rohan@example.com", OrderStatus.DELIVERED, PaymentMethod.COD, 15,
                        List.of(new ItemSpec("featherflight-pro-77", 0, 2))),
                new OrderSpec("demo@smashpoint.in", OrderStatus.DELIVERED, PaymentMethod.UPI, 9,
                        List.of(new ItemSpec("tourpro-6r-bag", 1, 1))),
                new OrderSpec("rohan@example.com", OrderStatus.DELIVERED, PaymentMethod.CARD, 12,
                        List.of(new ItemSpec("jumpstart-junior", 1, 1))),
                new OrderSpec("priya@example.com", OrderStatus.SHIPPED, PaymentMethod.NETBANKING, 4,
                        List.of(new ItemSpec("volt-strike-500", 0, 1))),
                new OrderSpec("rohan@example.com", OrderStatus.CONFIRMED, PaymentMethod.CARD, 2,
                        List.of(new ItemSpec("gripmaster-lite", 3, 1))),
                new OrderSpec("demo@smashpoint.in", OrderStatus.CANCELLED, PaymentMethod.WALLET, 7,
                        List.of(new ItemSpec("nylonstorm-club-76", 0, 1))),
                new OrderSpec("priya@example.com", OrderStatus.PAYMENT_PENDING, PaymentMethod.UPI, 1,
                        List.of(new ItemSpec("matchday-duffel", 1, 1))));
        List<Order> created = new ArrayList<>();
        int sequence = 1;
        for (OrderSpec spec : specs) {
            User user = users.get(spec.email());
            if (user == null) {
                continue;
            }
            Order order = buildOrder(user, spec, sequence++);
            if (order != null) {
                created.add(order);
            }
        }
        seedReviews(created);
    }

    private Order buildOrder(User user, OrderSpec spec, int sequence) {
        List<ProductVariant> variants = new ArrayList<>();
        List<Product> products = new ArrayList<>();
        for (ItemSpec item : spec.items()) {
            Product product = productCache.get(item.slug());
            if (product == null) {
                product = productRepository.findBySlug(item.slug()).orElse(null);
            }
            if (product == null) {
                return null;
            }
            List<ProductVariant> productVariants = variantRepository
                    .findByProductIdOrderByPriceAsc(product.getId());
            if (productVariants.isEmpty()) {
                return null;
            }
            variants.add(productVariants.get(Math.min(item.variantIndex(), productVariants.size() - 1)));
            products.add(product);
        }
        StoreSettings settings = contentService.settings();
        Instant placed = Instant.now().minus(spec.daysAgo(), ChronoUnit.DAYS);
        String orderNumber = "SP-" + placed.atZone(IST).format(DATE) + "-"
                + String.format("%05d", 10_000 + sequence);
        long subtotal = 0;
        long taxIncluded = 0;
        for (int i = 0; i < variants.size(); i++) {
            ProductVariant variant = variants.get(i);
            int quantity = spec.items().get(i).quantity();
            long line = variant.getPrice() * quantity;
            subtotal += line;
            int rate = variant.getProduct().effectiveTaxRate();
            taxIncluded += Math.round(line * rate / (100.0 + rate));
        }
        long shipping = subtotal >= settings.getFreeShippingThreshold() ? 0
                : settings.getStandardShippingFee();
        long codFee = spec.method() == PaymentMethod.COD ? settings.getCodFee() : 0;
        long total = subtotal + shipping + codFee;
        boolean paidStatus = spec.status() == OrderStatus.CONFIRMED || spec.status() == OrderStatus.PACKED
                || spec.status() == OrderStatus.SHIPPED || spec.status() == OrderStatus.DELIVERED;
        boolean codDelivered = spec.method() == PaymentMethod.COD
                && spec.status() == OrderStatus.DELIVERED;

        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setUser(user);
        order.setCustomerName(user.getName());
        order.setCustomerEmail(user.getEmail());
        order.setCustomerPhone(user.getPhone());
        order.setStatus(spec.status());
        order.setPaymentMethod(spec.method());
        order.setPaymentStatus(spec.status() == OrderStatus.PAYMENT_PENDING ? PaymentStatus.PENDING
                : spec.status() == OrderStatus.CANCELLED ? PaymentStatus.REFUNDED
                : paidStatus && !codDelivered && spec.method() == PaymentMethod.COD
                ? PaymentStatus.COD_PENDING : paidStatus ? PaymentStatus.PAID : PaymentStatus.PENDING);
        order.setSubtotal(subtotal);
        order.setDiscount(0);
        order.setShippingFee(shipping);
        order.setCodFee(codFee);
        order.setTaxIncluded(taxIncluded);
        order.setTotal(total);
        order.setRefundedAmount(spec.status() == OrderStatus.CANCELLED ? total : 0);
        order.setSellerId("SELF");
        order.setSellerLegalName(settings.getLegalName());
        order.setSellerAddress(settings.getAddressLine1() + ", " + settings.getCity() + " "
                + settings.getPincode());
        order.setSellerGstin(settings.getGstin());
        order.setPlaceOfSupply(user.getEmail().equals("priya@example.com") ? "Maharashtra"
                : user.getEmail().equals("rohan@example.com") ? "Delhi" : "Karnataka");
        order.setShippingAddress(snapshot(user));
        order.setBillingAddress(snapshot(user));
        order.setPlacedAt(placed);
        order.setReservationExpiresAt(placed.plus(15, ChronoUnit.MINUTES));
        if (spec.status() != OrderStatus.PAYMENT_PENDING && spec.status() != OrderStatus.CANCELLED) {
            order.setConfirmedAt(placed.plus(2, ChronoUnit.MINUTES));
            order.setInvoiceNumber("SP/INV/2026-27/" + String.format("%04d", 100 + sequence));
            order.setInvoiceDate(placed);
        }
        if (spec.status() == OrderStatus.PACKED || spec.status() == OrderStatus.SHIPPED
                || spec.status() == OrderStatus.DELIVERED) {
            order.setPackedAt(placed.plus(6, ChronoUnit.HOURS));
        }
        if (spec.status() == OrderStatus.SHIPPED || spec.status() == OrderStatus.DELIVERED) {
            order.setShippedAt(placed.plus(1, ChronoUnit.DAYS));
        }
        if (spec.status() == OrderStatus.DELIVERED) {
            order.setDeliveredAt(placed.plus(3, ChronoUnit.DAYS));
            order.setReturnDeadline(placed.plus(3 + 7, ChronoUnit.DAYS));
        }
        if (spec.status() == OrderStatus.CANCELLED) {
            order.setCancelledAt(placed.plus(3, ChronoUnit.HOURS));
            order.setCancelledBy("customer");
            order.setCancelReason("Ordered the wrong size");
        }
        order.getEvents().add(OrderEvent.of(order, OrderEventType.PLACED,
                "Order placed on SmashPoint.", user.getName()));
        if (paidStatus) {
            order.getEvents().add(OrderEvent.of(order, OrderEventType.PAYMENT_SUCCESS,
                    "Payment captured via " + spec.method().name() + ".", "Payment gateway"));
            order.getEvents().add(OrderEvent.of(order, OrderEventType.CONFIRMED,
                    "Order confirmed and stock allocated.", "System"));
        }
        if (spec.status() == OrderStatus.PACKED || spec.status() == OrderStatus.SHIPPED
                || spec.status() == OrderStatus.DELIVERED) {
            order.getEvents().add(OrderEvent.of(order, OrderEventType.PACKED,
                    "Packed at the Bengaluru fulfilment centre.", "Fulfilment team"));
        }
        if (spec.status() == OrderStatus.SHIPPED || spec.status() == OrderStatus.DELIVERED) {
            order.getEvents().add(OrderEvent.of(order, OrderEventType.SHIPPED,
                    "Handed to the courier partner.", "Fulfilment team"));
        }
        if (spec.status() == OrderStatus.DELIVERED) {
            order.getEvents().add(OrderEvent.of(order, OrderEventType.DELIVERED,
                    "Delivered to the customer.", "Courier partner"));
        }
        if (spec.status() == OrderStatus.CANCELLED) {
            order.getEvents().add(OrderEvent.of(order, OrderEventType.CANCELLED,
                    "Order cancelled before dispatch. Refund initiated.", "Customer"));
        }
        for (int i = 0; i < variants.size(); i++) {
            ProductVariant variant = variants.get(i);
            Product product = products.get(i);
            int quantity = spec.items().get(i).quantity();
            OrderItem item = new OrderItem();
            item.setOrder(order);
            item.setProduct(product);
            item.setVariant(variant);
            item.setProductName(product.getName());
            item.setSku(variant.getSku());
            item.setBrand(product.getBrand());
            item.setOptionSummary(optionSummary(variant));
            item.setHsnCode(product.getHsnCode());
            item.setQuantity(quantity);
            item.setMrp(variant.getMrp());
            item.setUnitPrice(variant.getPrice());
            item.setDiscountShare(0);
            long line = variant.getPrice() * quantity;
            item.setLineTotal(line);
            int rate = product.effectiveTaxRate();
            long tax = Math.round(line * rate / (100.0 + rate));
            item.setTaxRate(rate);
            item.setTaxAmount(tax);
            item.setTaxableValue(line - tax);
            item.setWarehouseId(bengaluru.getId());
            item.setSellerId("SELF");
            if (spec.status() == OrderStatus.CANCELLED) {
                item.setStatus(OrderItemStatus.CANCELLED);
                item.setCancelledQuantity(quantity);
            }
            order.getItems().add(item);
            if (paidStatus && spec.status() != OrderStatus.CANCELLED) {
                product.setTotalSold(product.getTotalSold() + quantity);
            }
        }
        orderRepository.save(order);
        if (paidStatus || spec.status() == OrderStatus.CANCELLED) {
            Payment payment = new Payment();
            payment.setOrder(order);
            payment.setProvider(PaymentProviderType.MOCK);
            payment.setMethod(spec.method());
            payment.setStatus(spec.status() == OrderStatus.CANCELLED
                    ? PaymentAttemptStatus.CAPTURED : PaymentAttemptStatus.CAPTURED);
            payment.setAmount(total);
            payment.setProviderOrderId("seed_order_" + orderNumber);
            payment.setProviderPaymentId("seed_pay_" + orderNumber);
            payment.setIdempotencyKey("seed_pay_" + orderNumber);
            payment.setPaidAt(placed.plus(1, ChronoUnit.MINUTES));
            payment.setNotes(spec.status() == OrderStatus.CANCELLED
                    ? "Seed payment, refunded after cancellation" : "Seed payment");
            paymentRepository.save(payment);
        }
        if (spec.method() == PaymentMethod.COD && spec.status() == OrderStatus.DELIVERED) {
            Payment payment = new Payment();
            payment.setOrder(order);
            payment.setProvider(PaymentProviderType.MOCK);
            payment.setMethod(PaymentMethod.COD);
            payment.setStatus(PaymentAttemptStatus.CAPTURED);
            payment.setAmount(total);
            payment.setProviderOrderId("seed_cod_" + orderNumber);
            payment.setProviderPaymentId("seed_cod_pay_" + orderNumber);
            payment.setIdempotencyKey("seed_cod_" + orderNumber);
            payment.setPaidAt(placed.plus(3, ChronoUnit.DAYS));
            payment.setNotes("Cash collected on delivery");
            paymentRepository.save(payment);
        }
        for (Product product : products) {
            productRepository.save(product);
        }
        return order;
    }

    private AddressSnapshot snapshot(User user) {
        Address address = addressRepository
                .findByUserIdOrderByDefaultShippingDescCreatedAtDesc(user.getId()).stream()
                .findFirst().orElse(null);
        if (address == null) {
            return AddressSnapshot.of(user.getName(), user.getPhone(), "SmashPoint customer",
                    null, "Bengaluru", "Karnataka", "560038", "India");
        }
        return AddressSnapshot.of(address.getFullName(), address.getPhone(), address.getLine1(),
                address.getLine2(), address.getCity(), address.getState(), address.getPincode(),
                address.getCountry());
    }

    private String optionSummary(ProductVariant variant) {
        if (variant.getOptionValues().isEmpty()) {
            return null;
        }
        return variant.getOptionValues().stream()
                .map(v -> v.getAttribute().getLabel() + ": " + v.getValue())
                .reduce((a, b) -> a + " · " + b).orElse(null);
    }

    private void seedReviews(List<Order> orders) {
        if (reviewRepository.count() > 0) {
            return;
        }
        String[] comments = {
                "The frame feels incredibly stable on smashes. String tension from the factory was spot on and the cover is genuinely premium.",
                "Comfortable straight out of the box. I played two hours on the first day with no foot pain and the grip is excellent on wooden courts.",
                "Flight is consistent and the feathers hold up better than the boxes I used before. Speed 77 is perfect for our Bengaluru hall.",
                "Great bag. The shoe pocket actually vents, the straps are comfortable and it swallows six rackets plus a towel and bottle.",
                "My daughter loves these. Good grip for a junior shoe and the strap makes them easy to put on. Sizing runs true.",
                "Delivery was quick and the racket was well packed. It is light and easy to swing, exactly what I needed as a beginner.",
                "Solid value for practice. The nylon shuttles survive our coaching drills and still fly straight."
        };
        int index = 0;
        List<Review> reviews = new ArrayList<>();
        for (Order order : orders) {
            if (order.getStatus() != OrderStatus.DELIVERED || order.getUser() == null) {
                continue;
            }
            for (OrderItem item : order.getItems()) {
                Review review = new Review();
                review.setProduct(item.getProduct());
                review.setUser(order.getUser());
                review.setOrderItem(item);
                review.setOrderNumber(order.getOrderNumber());
                review.setRating(index == 5 ? 3 : 4 + (index % 2));
                review.setTitle(index == 5 ? "Good for the price" : "Excellent addition to my kit");
                review.setComment(comments[Math.floorMod(index, comments.length)]);
                review.setStatus(index == 4 ? ReviewStatus.PENDING : ReviewStatus.APPROVED);
                review.setVerifiedPurchase(true);
                review.setHelpfulCount(Math.floorMod(index * 7, 24));
                reviews.add(review);
                index++;
            }
        }
        reviewRepository.saveAll(reviews);
        reviewRepository.flush();
        for (Product product : productCache.values()) {
            Object[] stats = reviewRepository.ratingStats(product.getId());
            if (stats != null && stats.length == 1 && stats[0] instanceof Object[] nested) {
                stats = nested;
            }
            double avg = stats == null || stats[0] == null ? 0 : ((Number) stats[0]).doubleValue();
            long count = stats == null || stats[1] == null ? 0 : ((Number) stats[1]).longValue();
            product.setAvgRating(BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP));
            product.setReviewCount((int) count);
            productRepository.save(product);
        }
    }

    // ------------------------------------------------------------------ complaints & wishlist

    private void seedComplaints(Map<String, User> users) {
        if (complaintRepository.count() > 0) {
            return;
        }
        Order order = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() == OrderStatus.DELIVERED
                        && o.getUser() != null
                        && o.getUser().getEmail().equals("demo@smashpoint.in"))
                .findFirst().orElse(null);
        if (order == null) {
            return;
        }
        Complaint complaint = new Complaint();
        complaint.setTicketNumber("CMP-" + ZonedDateTime.now(IST).format(DATE) + "-10001");
        complaint.setUser(order.getUser());
        complaint.setCustomerName(order.getUser().getName());
        complaint.setContactEmail(order.getUser().getEmail());
        complaint.setContactPhone(order.getUser().getPhone());
        complaint.setOrderNumber(order.getOrderNumber());
        complaint.setCategory(ComplaintCategory.PRODUCT_QUALITY);
        complaint.setSubject("Paint chip on the racket frame");
        complaint.setDescription("The AeroSmash Carbon 900 arrived with a small paint chip near the "
                + "10 o'clock position on the frame. The racket plays fine but I would like the chip "
                + "inspected and a partial refund or replacement cover.");
        complaint.setStatus(ComplaintStatus.OPEN);
        complaint.setPriority(ComplaintPriority.HIGH);
        complaint.setSlaDueAt(Instant.now().plus(18, ChronoUnit.HOURS));
        complaint.setResolutionDueAt(Instant.now().plus(28, ChronoUnit.DAYS));
        complaint.addMessage(message(AuthorType.SYSTEM, "SmashPoint",
                "Complaint received and routed to the product quality team.", false));
        complaint.addMessage(message(AuthorType.CUSTOMER, order.getUser().getName(),
                "Happy to send more photos if that helps.", false));
        complaintRepository.save(complaint);

        Order priyaOrder = orderRepository.findAll().stream()
                .filter(o -> o.getUser() != null
                        && o.getUser().getEmail().equals("priya@example.com")
                        && o.getStatus() == OrderStatus.DELIVERED)
                .findFirst().orElse(null);
        if (priyaOrder != null) {
            Complaint resolved = new Complaint();
            resolved.setTicketNumber("CMP-" + ZonedDateTime.now(IST).minus(5, ChronoUnit.DAYS)
                    .format(DATE) + "-10002");
            resolved.setUser(priyaOrder.getUser());
            resolved.setCustomerName(priyaOrder.getUser().getName());
            resolved.setContactEmail(priyaOrder.getUser().getEmail());
            resolved.setContactPhone(priyaOrder.getUser().getPhone());
            resolved.setOrderNumber(priyaOrder.getOrderNumber());
            resolved.setCategory(ComplaintCategory.PAYMENT);
            resolved.setSubject("Duplicate payment authorisation");
            resolved.setDescription("My card shows two authorisations for the same order. Please "
                    + "check and release the duplicate hold.");
            resolved.setStatus(ComplaintStatus.RESOLVED);
            resolved.setPriority(ComplaintPriority.URGENT);
            resolved.setSlaDueAt(Instant.now().minus(4, ChronoUnit.DAYS));
            resolved.setResolutionDueAt(Instant.now().plus(25, ChronoUnit.DAYS));
            resolved.setAcknowledgedAt(Instant.now().minus(5, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS));
            resolved.setFirstResponseAt(Instant.now().minus(5, ChronoUnit.DAYS).plus(2, ChronoUnit.HOURS));
            resolved.setResolvedAt(Instant.now().minus(3, ChronoUnit.DAYS));
            resolved.setResolutionSummary("The duplicate authorisation was identified with the payment "
                    + "partner and released. Only one capture remains. A confirmation was emailed.");
            resolved.setSatisfactionRating(5);
            resolved.setSatisfactionFeedback("Quick, clear and fixed within a day.");
            resolved.addMessage(message(AuthorType.SYSTEM, "SmashPoint",
                    "Complaint received and marked urgent.", false));
            resolved.addMessage(message(AuthorType.STAFF, "Meera Joshi",
                    "We have raised a trace with the payment partner and will update you within 24 hours.",
                    false));
            resolved.addMessage(message(AuthorType.STAFF, "Sneha Kulkarni",
                    resolved.getResolutionSummary(), false));
            complaintRepository.save(resolved);
        }
    }

    private ComplaintMessage message(AuthorType type, String author, String text,
                                     boolean internal) {
        ComplaintMessage message = new ComplaintMessage();
        message.setAuthorType(type);
        message.setAuthorName(author);
        message.setMessage(text);
        message.setInternal(internal);
        return message;
    }

    private void seedWishlist(Map<String, User> users) {
        User demo = users.get("demo@smashpoint.in");
        if (demo == null) {
            return;
        }
        if (wishlistRepository.count() == 0) {
            wishlist(demo, "volt-strike-500");
            wishlist(demo, "courtpulse-pro");
            wishlist(demo, "tourpro-6r-bag");
        }
        if (stockAlertRepository.count() == 0) {
            ProductVariant variant = variantRepository.findBySku("SP-SHOE-JSJ-UK6").orElse(null);
            if (variant != null) {
                StockAlert alert = new StockAlert();
                alert.setUser(demo);
                alert.setVariant(variant);
                alert.setStatus("WAITING");
                stockAlertRepository.save(alert);
            }
        }
    }

    private void wishlist(User user, String slug) {
        Product product = productCache.get(slug);
        if (product == null || wishlistRepository.existsByUserIdAndProductId(user.getId(), product.getId())) {
            return;
        }
        WishlistItem item = new WishlistItem();
        item.setUser(user);
        item.setProduct(product);
        wishlistRepository.save(item);
    }
}
