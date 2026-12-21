package com.smashpoint.auth.service;

import com.smashpoint.auth.beans.*;
import com.smashpoint.auth.beans.AddressResponse;
import com.smashpoint.auth.beans.RoleOption;
import com.smashpoint.auth.beans.StatusResponse;
import com.smashpoint.auth.beans.ToggleRequest;
import com.smashpoint.auth.beans.UpdateRolesRequest;
import com.smashpoint.auth.beans.UserDetail;
import com.smashpoint.auth.beans.UserRow;
import com.smashpoint.auth.controller.*;
import com.smashpoint.auth.entities.*;
import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.*;
import com.smashpoint.auth.repository.AddressRepository;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.common.ApiException;
import com.smashpoint.common.PagedResponse;
import com.smashpoint.notification.service.NotificationService;
import com.smashpoint.order.repository.OrderRepository;
import com.smashpoint.security.AuthUser;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

public interface AdminUserService {

    public PagedResponse<UserRow> search(String q, Role role, Boolean enabled, int page, int size);

    public PagedResponse<UserRow> customers(String q, int page, int size);

    public UserDetail detail(Long id);

    public UserRow updateRoles(Long id, UpdateRolesRequest request, AuthUser actor);

    public UserRow setEnabled(Long id, ToggleRequest request, AuthUser actor);

    public StatusResponse resetPassword(Long id, AuthUser actor);

    public List<RoleOption> roles();
}
