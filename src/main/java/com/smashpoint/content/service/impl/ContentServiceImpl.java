package com.smashpoint.content.service.impl;

import com.smashpoint.common.ApiException;
import com.smashpoint.common.SlugUtils;
import com.smashpoint.config.AppProperties;
import com.smashpoint.config.StoreSettingsProperties;
import com.smashpoint.content.beans.*;
import com.smashpoint.content.beans.BannerRequest;
import com.smashpoint.content.beans.BannerView;
import com.smashpoint.content.beans.PageRequest;
import com.smashpoint.content.beans.PageSummary;
import com.smashpoint.content.beans.PageView;
import com.smashpoint.content.beans.PincodeRequest;
import com.smashpoint.content.beans.PincodeView;
import com.smashpoint.content.beans.PublicSettings;
import com.smashpoint.content.beans.ServiceabilityResponse;
import com.smashpoint.content.beans.SettingsUpdateRequest;
import com.smashpoint.content.beans.SettingsView;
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
import com.smashpoint.content.repository.StoreSettingsRepository;
import com.smashpoint.content.service.*;
import com.smashpoint.content.service.ContentService;
import com.smashpoint.inventory.entities.Warehouse;
import com.smashpoint.inventory.repository.WarehouseRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ContentServiceImpl implements ContentService {

    private final StoreSettingsRepository settingsRepository;
    private final CmsPageRepository pageRepository;
    private final BannerRepository bannerRepository;
    private final DeliveryPincodeRepository pincodeRepository;
    private final WarehouseRepository warehouseRepository;
    private final AppProperties appProperties;

    @Transactional
    public StoreSettings settings() {
        return settingsRepository.findAll().stream().findFirst().orElseGet(() -> {
            StoreSettings settings = new StoreSettings();
            applyDefaults(settings);
            return settingsRepository.save(settings);
        });
    }

    private void applyDefaults(StoreSettings s) {
        StoreSettingsProperties d = appProperties.getStoreSettings();
        s.setStoreName(d.getStoreName());
        s.setLegalName(d.getLegalName());
        s.setSupportEmail(d.getSupportEmail());
        s.setSupportPhone(d.getSupportPhone());
        s.setWhatsappNumber(d.getWhatsappNumber());
        s.setAddressLine1(d.getAddressLine1());
        s.setAddressLine2(d.getAddressLine2());
        s.setCity(d.getCity());
        s.setState(d.getState());
        s.setPincode(d.getPincode());
        s.setCountry(d.getCountry());
        s.setGstin(d.getGstin());
        s.setPan(d.getPan());
        s.setCin(d.getCin());
        s.setGrievanceOfficerName(d.getGrievanceOfficerName());
        s.setGrievanceOfficerEmail(d.getGrievanceOfficerEmail());
        s.setGrievanceOfficerPhone(d.getGrievanceOfficerPhone());
        s.setGrievanceOfficerAddress(d.getGrievanceOfficerAddress());
        s.setNchUrl(d.getNchUrl());
        s.setCurrency(d.getCurrency());
        s.setFreeShippingThreshold(d.getFreeShippingThreshold());
        s.setStandardShippingFee(d.getStandardShippingFee());
        s.setCodFee(d.getCodFee());
        s.setCodOrderLimit(d.getCodOrderLimit());
        s.setMinOrderValue(d.getMinOrderValue());
        s.setDefaultReturnWindowDays(d.getDefaultReturnWindowDays());
        s.setLowStockThreshold(d.getLowStockThreshold());
        s.setTaxInclusive(d.isTaxInclusive());
        s.setInvoicePrefix(d.getInvoicePrefix());
        s.setOrderPrefix(d.getOrderPrefix());
        s.setDarkPatternAuditYear(d.getDarkPatternAuditYear());
        s.setPolicyEffectiveDate(d.getPolicyEffectiveDate());
        s.setPrivacyEmail(d.getPrivacyEmail());
        s.setMinimumAge(d.getMinimumAge());
    }

    public SettingsView settingsView() {
        return toView(settings());
    }

    public PublicSettings publicSettings() {
        StoreSettings s = settings();
        return new PublicSettings(s.getStoreName(), s.getLegalName(), s.getSupportEmail(),
                s.getSupportPhone(), s.getAddressLine1(), s.getAddressLine2(), s.getCity(), s.getState(),
                s.getPincode(), s.getCountry(), s.getGstin(), s.getGrievanceOfficerName(),
                s.getGrievanceOfficerEmail(), s.getGrievanceOfficerPhone(), s.getGrievanceOfficerAddress(),
                s.getNchUrl(), s.getCurrency(), s.getFreeShippingThreshold(), s.getStandardShippingFee(),
                s.getCodFee(), s.getCodOrderLimit(), s.getDefaultReturnWindowDays(),
                s.getDarkPatternAuditYear(), s.getPolicyEffectiveDate(), s.getPrivacyEmail());
    }

    @Transactional
    public SettingsView updateSettings(SettingsUpdateRequest request) {
        StoreSettings s = settings();
        s.setStoreName(request.storeName().trim());
        s.setLegalName(request.legalName().trim());
        s.setSupportEmail(request.supportEmail().trim());
        s.setSupportPhone(request.supportPhone().trim());
        s.setWhatsappNumber(request.whatsappNumber());
        s.setAddressLine1(request.addressLine1().trim());
        s.setAddressLine2(request.addressLine2());
        s.setCity(request.city().trim());
        s.setState(request.state().trim());
        s.setPincode(request.pincode());
        s.setCountry(request.country().trim());
        s.setGstin(request.gstin());
        s.setPan(request.pan());
        s.setCin(request.cin());
        s.setGrievanceOfficerName(request.grievanceOfficerName().trim());
        s.setGrievanceOfficerEmail(request.grievanceOfficerEmail().trim());
        s.setGrievanceOfficerPhone(request.grievanceOfficerPhone().trim());
        s.setGrievanceOfficerAddress(request.grievanceOfficerAddress().trim());
        s.setNchUrl(request.nchUrl());
        s.setCurrency(request.currency().trim().toUpperCase());
        s.setFreeShippingThreshold(request.freeShippingThreshold());
        s.setStandardShippingFee(request.standardShippingFee());
        s.setCodFee(request.codFee());
        s.setCodOrderLimit(request.codOrderLimit());
        s.setMinOrderValue(request.minOrderValue());
        s.setDefaultReturnWindowDays(request.defaultReturnWindowDays());
        s.setLowStockThreshold(request.lowStockThreshold());
        s.setTaxInclusive(request.taxInclusive());
        s.setInvoicePrefix(request.invoicePrefix().trim());
        s.setOrderPrefix(request.orderPrefix().trim());
        s.setDarkPatternAuditYear(request.darkPatternAuditYear());
        s.setPolicyEffectiveDate(request.policyEffectiveDate());
        s.setPrivacyEmail(request.privacyEmail().trim());
        s.setMinimumAge(request.minimumAge());
        return toView(settingsRepository.save(s));
    }

    // --------------------------------------------------------------- pages

    @Transactional(readOnly = true)
    public List<PageSummary> pages() {
        return pageRepository.findByPublishedTrueOrderByDisplayOrderAsc().stream()
                .map(p -> new PageSummary(p.getId(), p.getSlug(), p.getTitle(),
                        p.isShowInFooter(), p.getDisplayOrder(), p.getEffectiveDate()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PageView page(String slug) {
        CmsPage page = pageRepository.findBySlugAndPublishedTrue(slug)
                .orElseThrow(() -> ApiException.notFound("Page not found."));
        return pageView(page);
    }

    @Transactional(readOnly = true)
    public List<PageView> adminPages() {
        return pageRepository.findAll(org.springframework.data.domain.Sort.by("displayOrder").ascending())
                .stream().map(this::pageView).toList();
    }

    @Transactional
    public PageView createPage(PageRequest request) {
        CmsPage page = new CmsPage();
        page.setSlug(SlugUtils.uniqueSlug(request.slug() == null || request.slug().isBlank()
                ? request.title() : request.slug(), pageRepository::existsBySlug));
        applyPage(page, request);
        pageRepository.save(page);
        return pageView(page);
    }

    @Transactional
    public PageView updatePage(Long id, PageRequest request) {
        CmsPage page = pageRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Page not found."));
        if (request.slug() != null && !request.slug().isBlank()) {
            String slug = SlugUtils.slugify(request.slug());
            if (pageRepository.existsBySlugAndIdNot(slug, id)) {
                throw ApiException.conflict("SLUG_TAKEN", "That page URL is already in use.");
            }
            page.setSlug(slug);
        }
        applyPage(page, request);
        pageRepository.save(page);
        return pageView(page);
    }

    @Transactional
    public void deletePage(Long id) {
        CmsPage page = pageRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Page not found."));
        pageRepository.delete(page);
    }

    // --------------------------------------------------------------- banners

    @Transactional(readOnly = true)
    public List<BannerView> activeBanners() {
        return bannerRepository.findActive().stream().map(this::bannerView).toList();
    }

    @Transactional(readOnly = true)
    public List<BannerView> adminBanners() {
        return bannerRepository.findAll(org.springframework.data.domain.Sort.by("position").ascending())
                .stream().map(this::bannerView).toList();
    }

    @Transactional
    public BannerView createBanner(BannerRequest request) {
        Banner banner = new Banner();
        applyBanner(banner, request);
        bannerRepository.save(banner);
        return bannerView(banner);
    }

    @Transactional
    public BannerView updateBanner(Long id, BannerRequest request) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Banner not found."));
        applyBanner(banner, request);
        bannerRepository.save(banner);
        return bannerView(banner);
    }

    @Transactional
    public void deleteBanner(Long id) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Banner not found."));
        bannerRepository.delete(banner);
    }

    // ------------------------------------------------------------ serviceability

    @Transactional(readOnly = true)
    public ServiceabilityResponse serviceability(String pincode) {
        if (pincode == null || !pincode.matches("^[1-9][0-9]{5}$")) {
            throw ApiException.badRequest("Enter a valid 6-digit PIN code.");
        }
        Optional<DeliveryPincode> found = pincodeRepository.findByPincodeAndActiveTrue(pincode);
        if (found.isEmpty()) {
            return new ServiceabilityResponse(false, pincode, null, null, false,
                    0, 0, null, "We do not deliver to this PIN code yet.");
        }
        DeliveryPincode p = found.get();
        return new ServiceabilityResponse(true, p.getPincode(), p.getCity(), p.getState(),
                p.isCodAvailable(), p.getEtaMinDays(), p.getEtaMaxDays(), p.getWarehouse().getName(),
                "Delivery in " + p.getEtaMinDays() + "–" + p.getEtaMaxDays() + " business days.");
    }

    // Not annotated @Transactional: callers intentionally catch the not-serviceable case to
    // return a quote with serviceability=false. A participating read-only transaction that
    // throws would otherwise be marked rollback-only even though the caller handled it.
    public DeliveryPincode requireServiceable(String pincode) {
        return pincodeRepository.findByPincodeAndActiveTrue(pincode)
                .orElseThrow(() -> ApiException.badRequest("We do not deliver to PIN code " + pincode + " yet."));
    }

    @Transactional(readOnly = true)
    public List<PincodeView> pincodes() {
        return pincodeRepository.findAllByOrderByPincodeAsc().stream().map(this::pincodeView).toList();
    }

    @Transactional
    public PincodeView createPincode(PincodeRequest request) {
        if (pincodeRepository.findByPincode(request.pincode()).isPresent()) {
            throw ApiException.conflict("PINCODE_EXISTS", "That PIN code is already configured.");
        }
        DeliveryPincode pincode = new DeliveryPincode();
        applyPincode(pincode, request);
        pincodeRepository.save(pincode);
        return pincodeView(pincode);
    }

    @Transactional
    public PincodeView updatePincode(Long id, PincodeRequest request) {
        DeliveryPincode pincode = pincodeRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("PIN code not found."));
        if (pincodeRepository.existsByPincodeAndIdNot(request.pincode(), id)) {
            throw ApiException.conflict("PINCODE_EXISTS", "That PIN code is already configured.");
        }
        applyPincode(pincode, request);
        pincodeRepository.save(pincode);
        return pincodeView(pincode);
    }

    @Transactional
    public void deletePincode(Long id) {
        DeliveryPincode pincode = pincodeRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("PIN code not found."));
        pincodeRepository.delete(pincode);
    }

    // --------------------------------------------------------------- mapping

    private void applyPage(CmsPage page, PageRequest request) {
        page.setTitle(request.title().trim());
        page.setContent(request.content());
        page.setSeoTitle(request.seoTitle());
        page.setSeoDescription(request.seoDescription());
        if (request.published() != null) {
            page.setPublished(request.published());
        }
        if (request.showInFooter() != null) {
            page.setShowInFooter(request.showInFooter());
        }
        if (request.displayOrder() != null) {
            page.setDisplayOrder(request.displayOrder());
        }
        page.setEffectiveDate(request.effectiveDate());
    }

    private void applyBanner(Banner banner, BannerRequest request) {
        banner.setTitle(request.title().trim());
        banner.setSubtitle(request.subtitle());
        banner.setCtaLabel(request.ctaLabel());
        banner.setTargetUrl(request.targetUrl());
        banner.setImageUrl(request.imageUrl());
        if (request.theme() != null) {
            banner.setTheme(request.theme());
        }
        if (request.position() != null) {
            banner.setPosition(request.position());
        }
        if (request.active() != null) {
            banner.setActive(request.active());
        }
        if (request.publicOffer() != null) {
            banner.setPublicOffer(request.publicOffer());
        }
        banner.setStartsAt(request.startsAt());
        banner.setEndsAt(request.endsAt());
    }

    private void applyPincode(DeliveryPincode pincode, PincodeRequest request) {
        Warehouse warehouse = warehouseRepository.findById(request.warehouseId())
                .orElseThrow(() -> ApiException.notFound("Warehouse not found."));
        pincode.setPincode(request.pincode());
        pincode.setCity(request.city().trim());
        pincode.setState(request.state().trim());
        pincode.setWarehouse(warehouse);
        if (request.codAvailable() != null) {
            pincode.setCodAvailable(request.codAvailable());
        }
        if (request.etaMinDays() != null) {
            pincode.setEtaMinDays(request.etaMinDays());
        }
        if (request.etaMaxDays() != null) {
            pincode.setEtaMaxDays(request.etaMaxDays());
        }
        if (request.active() != null) {
            pincode.setActive(request.active());
        }
    }

    private SettingsView toView(StoreSettings s) {
        return new SettingsView(s.getId(), s.getStoreName(), s.getLegalName(),
                s.getSupportEmail(), s.getSupportPhone(), s.getWhatsappNumber(), s.getAddressLine1(),
                s.getAddressLine2(), s.getCity(), s.getState(), s.getPincode(), s.getCountry(),
                s.getGstin(), s.getPan(), s.getCin(), s.getGrievanceOfficerName(),
                s.getGrievanceOfficerEmail(), s.getGrievanceOfficerPhone(), s.getGrievanceOfficerAddress(),
                s.getNchUrl(), s.getCurrency(), s.getFreeShippingThreshold(), s.getStandardShippingFee(),
                s.getCodFee(), s.getCodOrderLimit(), s.getMinOrderValue(), s.getDefaultReturnWindowDays(),
                s.getLowStockThreshold(), s.isTaxInclusive(), s.getInvoicePrefix(), s.getOrderPrefix(),
                s.getDarkPatternAuditYear(), s.getPolicyEffectiveDate(), s.getPrivacyEmail(), s.getMinimumAge());
    }

    private PageView pageView(CmsPage page) {
        return new PageView(page.getId(), page.getSlug(), page.getTitle(), page.getContent(),
                page.getSeoTitle(), page.getSeoDescription(), page.isPublished(), page.isShowInFooter(),
                page.getDisplayOrder(), page.getEffectiveDate(), page.getUpdatedAt());
    }

    private BannerView bannerView(Banner banner) {
        return new BannerView(banner.getId(), banner.getTitle(), banner.getSubtitle(),
                banner.getCtaLabel(), banner.getTargetUrl(), banner.getImageUrl(), banner.getTheme(),
                banner.getPosition(), banner.isActive(), banner.isPublicOffer(), banner.getStartsAt(),
                banner.getEndsAt());
    }

    private PincodeView pincodeView(DeliveryPincode p) {
        return new PincodeView(p.getId(), p.getPincode(), p.getCity(), p.getState(),
                p.getWarehouse().getId(), p.getWarehouse().getName(), p.isCodAvailable(),
                p.getEtaMinDays(), p.getEtaMaxDays(), p.isActive());
    }
}
