package com.smashpoint.auth.service;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.IssuedOtp;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.OtpPurpose;
import com.smashpoint.auth.entities.OtpToken;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.OtpTokenRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.config.AppProperties;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface OtpService {

    public IssuedOtp issue(String identifier, OtpPurpose purpose, String existingChallengeId);

    public OtpToken validate(String identifier, String code, OtpPurpose purpose);

    public OtpToken validateChallenge(String challengeId, String code);

    public void invalidate(String identifier, OtpPurpose purpose);
}
