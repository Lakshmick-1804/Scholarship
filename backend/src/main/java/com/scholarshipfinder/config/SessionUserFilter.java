package com.scholarshipfinder.config;

import com.scholarshipfinder.repository.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Objects;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/** Ends a session if the account was removed, or its password or role has changed. */
class SessionUserFilter extends OncePerRequestFilter {
    private final UserRepository users;

    SessionUserFilter(UserRepository users) {
        this.users = users;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AppUser current) {
            boolean stillValid = users.findById(current.id())
                    .map(u -> Objects.equals(u.getPasswordHash(), current.passwordHash())
                            && u.getRole().equals(current.role()))
                    .orElse(false);
            if (!stillValid) {
                SecurityContextHolder.clearContext();
                if (request.getSession(false) != null) request.getSession(false).invalidate();
            }
        }
        chain.doFilter(request, response);
    }
}
