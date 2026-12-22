package com.scholarshipfinder.config;

import com.scholarshipfinder.exception.ApiException;
import com.scholarshipfinder.repository.UserRepository;
import com.scholarshipfinder.service.AuditLogService;
import com.scholarshipfinder.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AnonymousAuthenticationFilter;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;

@Configuration
public class SecurityConfig {
    @Value("${app.google.client-id}")
    private String googleClientId;
    @Value("${app.google.client-secret}")
    private String googleClientSecret;

    public boolean googleEnabled() {
        return !googleClientId.isBlank() && !googleClientSecret.isBlank();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService(UserRepository users) {
        return email -> users.findByEmail(AuthService.normalise(email))
                .filter(u -> u.getPasswordHash() != null)
                .map(AppUser::from)
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityContextRepository securityContextRepository() {
        return new HttpSessionSecurityContextRepository();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http, SecurityContextRepository contexts,
                                           UserRepository users, AuthService authService,
                                           AuditLogService audit) throws Exception {
        http
            .securityContext(c -> c.securityContextRepository(contexts))
            .csrf(csrf -> csrf.spa())
            .addFilterBefore(new SessionUserFilter(users), AnonymousAuthenticationFilter.class)
            .authorizeHttpRequests(a -> a
                .requestMatchers("/", "/*.html", "/css/**", "/js/**", "/assets/**", "/error").permitAll()
                .requestMatchers(HttpMethod.GET, "/api/scholarships", "/api/scholarships/*",
                        "/api/auth/me", "/api/auth/providers").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login",
                        "/api/auth/forgot-password", "/api/auth/reset-password").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/saved/**", "/api/eligibility/**", "/api/student/**",
                        "/api/deadlines").hasRole("STUDENT")
                .anyRequest().authenticated())
            .exceptionHandling(e -> e
                .authenticationEntryPoint((req, res, ex) -> json(res, 401, "Please log in"))
                .accessDeniedHandler((req, res, ex) -> json(res, 403, "You do not have permission to do this")))
            .logout(l -> l
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler((req, res, auth) -> {
                    if (auth != null && auth.getPrincipal() instanceof AppUser u) {
                        audit.log("users", u.id(), "LOGOUT", u.id(), "Logged out");
                    }
                    res.setStatus(204);
                }));

        if (googleEnabled()) {
            var google = CommonOAuth2Provider.GOOGLE.getBuilder("google")
                    .clientId(googleClientId).clientSecret(googleClientSecret).build();
            http.oauth2Login(o -> o
                .loginPage("/login.html")
                .clientRegistrationRepository(new InMemoryClientRegistrationRepository(google))
                .failureUrl("/login.html?error=google")
                .successHandler((req, res, auth) -> {
                    OidcUser googleUser = (OidcUser) auth.getPrincipal();
                    SecurityContext context = SecurityContextHolder.createEmptyContext();
                    String target = "/login.html?error=google";
                    try {
                        if (Boolean.TRUE.equals(googleUser.getEmailVerified())) {
                            AppUser user = AppUser.from(authService.googleLogin(
                                    googleUser.getEmail(), googleUser.getFullName(), googleUser.getSubject()));
                            context.setAuthentication(UsernamePasswordAuthenticationToken
                                    .authenticated(user, null, user.getAuthorities()));
                            target = user.role().equals("ADMIN")
                                    ? "/admin-dashboard.html" : "/student-dashboard.html";
                        }
                    } catch (ApiException rejected) {
                        target = "/login.html?error=google";
                    }
                    SecurityContextHolder.setContext(context);
                    contexts.saveContext(context, req, res);
                    res.sendRedirect(target);
                }));
        }
        return http.build();
    }

    private static void json(HttpServletResponse res, int status, String message) throws IOException {
        res.setStatus(status);
        res.setContentType("application/json");
        res.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
