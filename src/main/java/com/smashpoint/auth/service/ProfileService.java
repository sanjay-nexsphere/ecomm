package com.smashpoint.auth.service;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AddressResponse;
import com.smashpoint.auth.beans.ChangePasswordRequest;
import com.smashpoint.auth.beans.ConsentRequest;
import com.smashpoint.auth.beans.ProfileUpdateRequest;
import com.smashpoint.auth.beans.UserSummary;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.AddressRepository;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.ContactUtils;
import com.smashpoint.security.CurrentUserService;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface ProfileService {

    public UserSummary getProfile();

    public UserSummary updateProfile(ProfileUpdateRequest request);

    public UserSummary updateConsent(ConsentRequest request);

    public void changePassword(ChangePasswordRequest request);

    public void deleteAccount();

    public Map<String, Object> exportData();
}
