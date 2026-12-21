package com.smashpoint.content.service;

import com.smashpoint.common.ApiException;
import com.smashpoint.common.SlugUtils;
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
import com.smashpoint.inventory.entities.Warehouse;
import com.smashpoint.inventory.repository.WarehouseRepository;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface ContentService {

    public StoreSettings settings();

    public SettingsView settingsView();

    public PublicSettings publicSettings();

    public SettingsView updateSettings(SettingsUpdateRequest request);

    public List<PageSummary> pages();

    public PageView page(String slug);

    public List<PageView> adminPages();

    public PageView createPage(PageRequest request);

    public PageView updatePage(Long id, PageRequest request);

    public void deletePage(Long id);

    public List<BannerView> activeBanners();

    public List<BannerView> adminBanners();

    public BannerView createBanner(BannerRequest request);

    public BannerView updateBanner(Long id, BannerRequest request);

    public void deleteBanner(Long id);

    public ServiceabilityResponse serviceability(String pincode);

    public DeliveryPincode requireServiceable(String pincode);

    public List<PincodeView> pincodes();

    public PincodeView createPincode(PincodeRequest request);

    public PincodeView updatePincode(Long id, PincodeRequest request);

    public void deletePincode(Long id);
}
