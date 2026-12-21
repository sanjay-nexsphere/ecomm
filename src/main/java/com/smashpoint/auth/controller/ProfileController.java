package com.smashpoint.auth.controller;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AddressRequest;
import com.smashpoint.auth.beans.AddressResponse;
import com.smashpoint.auth.beans.ChangePasswordRequest;
import com.smashpoint.auth.beans.ConsentRequest;
import com.smashpoint.auth.beans.ProfileUpdateRequest;
import com.smashpoint.auth.beans.UserSummary;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.Address;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.AddressRepository;
import com.smashpoint.auth.service.*;
import com.smashpoint.auth.service.ProfileService;
import com.smashpoint.common.ApiException;
import com.smashpoint.security.AuthUser;
import com.smashpoint.security.CurrentUserService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProfileController {

    private final ProfileService profileService;
    private final AddressRepository addressRepository;
    private final CurrentUserService currentUserService;

    @GetMapping("/profile")
    public ResponseEntity<UserSummary> profile() {
        return ResponseEntity.ok(profileService.getProfile());
    }

    @PutMapping("/profile")
    public ResponseEntity<UserSummary> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return ResponseEntity.ok(profileService.updateProfile(request));
    }

    @PutMapping("/profile/consent")
    public ResponseEntity<UserSummary> consent(@RequestBody ConsentRequest request) {
        return ResponseEntity.ok(profileService.updateConsent(request));
    }

    @PutMapping("/profile/password")
    public ResponseEntity<Map<String, String>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(request);
        return ResponseEntity.ok(Map.of("message", "Password updated."));
    }

    @DeleteMapping("/profile")
    public ResponseEntity<Map<String, String>> deleteAccount() {
        profileService.deleteAccount();
        return ResponseEntity.ok(Map.of("message", "Your account has been deleted and personal details anonymised."));
    }

    @GetMapping("/profile/export")
    public ResponseEntity<Map<String, Object>> export() {
        return ResponseEntity.ok(profileService.exportData());
    }

    @GetMapping("/addresses")
    public ResponseEntity<List<AddressResponse>> addresses() {
        AuthUser user = currentUserService.requireCustomer();
        List<AddressResponse> addresses = addressRepository.findByUserIdOrderByDefaultShippingDescCreatedAtDesc(user.id())
                .stream().map(AddressResponse::from).toList();
        return ResponseEntity.ok(addresses);
    }

    @PostMapping("/addresses")
    public ResponseEntity<AddressResponse> createAddress(@Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(saveAddress(null, request));
    }

    @PutMapping("/addresses/{id}")
    public ResponseEntity<AddressResponse> updateAddress(@PathVariable Long id,
                                                  @Valid @RequestBody AddressRequest request) {
        return ResponseEntity.ok(saveAddress(id, request));
    }

    @DeleteMapping("/addresses/{id}")
    public ResponseEntity<Map<String, String>> deleteAddress(@PathVariable Long id) {
        AuthUser user = currentUserService.requireCustomer();
        Address address = addressRepository.findById(id)
                .filter(a -> a.getUser().getId().equals(user.id()))
                .orElseThrow(() -> ApiException.notFound("Address not found."));
        addressRepository.delete(address);
        return ResponseEntity.ok(Map.of("message", "Address removed."));
    }

    @PostMapping("/addresses/{id}/default")
    public ResponseEntity<AddressResponse> makeDefault(@PathVariable Long id) {
        AuthUser user = currentUserService.requireCustomer();
        Address address = addressRepository.findById(id)
                .filter(a -> a.getUser().getId().equals(user.id()))
                .orElseThrow(() -> ApiException.notFound("Address not found."));
        addressRepository.findByUserIdOrderByDefaultShippingDescCreatedAtDesc(user.id()).forEach(a -> {
            a.setDefaultShipping(a.getId().equals(address.getId()));
            addressRepository.save(a);
        });
        return ResponseEntity.ok(AddressResponse.from(address));
    }

    private AddressResponse saveAddress(Long id, AddressRequest request) {
        AuthUser authUser = currentUserService.requireCustomer();
        User user = currentUserService.requireUserEntity();
        List<Address> existing = addressRepository.findByUserIdOrderByDefaultShippingDescCreatedAtDesc(user.getId());
        Address address = id == null ? new Address() : existing.stream().filter(a -> a.getId().equals(id)).findFirst()
                .orElseThrow(() -> ApiException.notFound("Address not found."));
        if (id == null && existing.size() >= 10) {
            throw ApiException.badRequest("You can save up to 10 addresses. Remove one to add another.");
        }
        boolean makeDefault = id == null ? existing.isEmpty() : Boolean.TRUE.equals(request.defaultShipping());
        if (makeDefault) {
            existing.forEach(a -> {
                a.setDefaultShipping(false);
                addressRepository.save(a);
            });
            address.setDefaultShipping(true);
        } else if (request.defaultShipping() != null) {
            address.setDefaultShipping(request.defaultShipping());
        }
        if (request.defaultBilling() != null) {
            address.setDefaultBilling(request.defaultBilling());
        }
        address.setUser(user);
        address.setLabel(request.label() == null || request.label().isBlank() ? "Home" : request.label());
        address.setFullName(request.fullName().trim());
        address.setPhone(request.phone());
        address.setLine1(request.line1().trim());
        address.setLine2(request.line2());
        address.setCity(request.city().trim());
        address.setState(request.state().trim());
        address.setPincode(request.pincode());
        address.setCountry("India");
        addressRepository.save(address);
        return AddressResponse.from(address);
    }
}
