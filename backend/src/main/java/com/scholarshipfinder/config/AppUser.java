package com.scholarshipfinder.config;

import com.scholarshipfinder.entity.User;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

/** The logged-in user kept in the session. */
public record AppUser(Long id, String fullName, String email, String passwordHash, String role)
        implements UserDetails {

    public static AppUser from(User u) {
        return new AppUser(u.getId(), u.getFullName(), u.getEmail(), u.getPasswordHash(), u.getRole());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() {
        return passwordHash;
    }

    @Override
    public String getUsername() {
        return email;
    }
}
