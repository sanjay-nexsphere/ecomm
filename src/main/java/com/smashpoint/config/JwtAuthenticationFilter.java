package com.smashpoint.config;

import com.smashpoint.auth.entities.Role;
import com.smashpoint.auth.entities.User;
import com.smashpoint.auth.repository.UserRepository;
import com.smashpoint.security.AuthUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserRepository userRepository;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String token = resolveToken(request);
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parse(token);
                String type = claims.get("type", String.class);
                if ("USER".equals(type)) {
                    Long userId = Long.valueOf(claims.getSubject());
                    userRepository.findActiveById(userId).filter(User::isEnabled).ifPresent(user -> {
                        Set<Role> roles = new HashSet<>(user.getRoles());
                        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
                        roles.forEach(role -> authorities.add(new SimpleGrantedAuthority("ROLE_" + role.name())));
                        AuthUser principal = new AuthUser(user.getId(), user.getName(), user.getEmail(),
                                user.getPhone(), roles, false, null);
                        UsernamePasswordAuthenticationToken authentication =
                                new UsernamePasswordAuthenticationToken(principal, null, authorities);
                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    });
                } else if ("GUEST".equals(type)) {
                    String contact = claims.get("contact", String.class);
                    String name = claims.get("name", String.class);
                    AuthUser principal = new AuthUser(null, name, null, null, Set.of(), true, contact);
                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(principal, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_GUEST")));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                // Invalid or expired token: continue as anonymous.
            }
        }
        chain.doFilter(request, response);
    }

    private String resolveToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (StringUtils.hasText(header) && header.startsWith("Bearer ")) {
            return header.substring(7);
        }
        // Invoice and fulfilment documents are often opened in a browser tab where headers cannot be set.
        if (request.getRequestURI().matches(".*/(invoice|packing-slip|pick-list)$")
                || request.getRequestURI().matches(".*/documents/.*")) {
            String queryToken = request.getParameter("token");
            if (StringUtils.hasText(queryToken)) {
                return queryToken;
            }
        }
        return null;
    }
}
