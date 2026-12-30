package com.authService.authService.Configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.authService.authService.Exceptions.AuthException;
import com.authService.authService.JwtFilters.JwtAuthenticationFilter;
import com.authService.authService.Service.UserService;

import lombok.RequiredArgsConstructor;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@RequiredArgsConstructor
public class Config {

    private final UserService userService;
    private final AuthException authException;
    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final CorsConfigurationSource corsConfigurationSource;

    @Bean
    public PasswordEncoder passwordEncoder(){
        return new BCryptPasswordEncoder();
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider(){
        DaoAuthenticationProvider authenticationProvider=new DaoAuthenticationProvider(userService);
        authenticationProvider.setPasswordEncoder(passwordEncoder());
        return authenticationProvider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http){
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf->csrf.disable())
                .sessionManagement(session->session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth->auth
                        // public endpoints
                        .requestMatchers(HttpMethod.POST, "/api/v1/register","/api/v1/login").permitAll()
                        // user-accessible
                        .requestMatchers(HttpMethod.GET,   "/api/v1/profile").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/becomeHost").authenticated()
                        // admin-only
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/roles/remove", "/api/v1/roles/assign").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/v1/bookings/calculate").permitAll()
                        .requestMatchers("/api/v1/catalogue/internal/**", "/api/v1/bookings/internal/**", "/api/v1/images/internal/**").denyAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/internal/users/*").permitAll()

                        .requestMatchers(HttpMethod.GET,"/api/v1/catalogue/public/properties/feed","/api/v1/catalogue/public/properties/*",
                                "/api/v1/catalogue/public/properties/search").permitAll()
                        .requestMatchers("/api/register","/api/login").permitAll()

                        .requestMatchers("/api/catalogue/user/**").permitAll()
                        .requestMatchers("/api/catalogue/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/catalogue/host/**").hasAnyRole("HOST", "ADMIN")
                        // booking service
                        .requestMatchers(HttpMethod.GET, "/api/v1/bookings/availability/room/*/available-dates",
                                "/api/v1/bookings/availability/room/*/unavailable-dates").permitAll()
                        .requestMatchers(HttpMethod.POST,"/api/v1/bookings").hasRole("GUEST")
                        .requestMatchers(HttpMethod.PATCH,"/api/v1/bookings/*/cancel","/api/v1/bookings/*/rooms/*/cancel").hasRole("GUEST")
                        .requestMatchers(HttpMethod.POST,"/api/v1/bookings/*/payments/initiate").hasRole("GUEST")
                        .requestMatchers(HttpMethod.PATCH,"/api/v1/bookings/*/payments/confirm").hasRole("GUEST")
                        .requestMatchers(HttpMethod.GET,"/api/v1/bookings/properties/*").hasRole("HOST")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/bookings/*/rooms/*/cancel/host","/api/v1/bookings/*/rooms/*/check-in","/api/v1/bookings/*/rooms/*/check-out").hasRole("HOST")
                        .requestMatchers(HttpMethod.GET,"/api/v1/bookings/my").hasAnyRole("GUEST", "HOST")
                        // Catalogue Service
                        .requestMatchers(HttpMethod.POST,"/api/v1/catalogue/amenities").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE,"/api/v1/catalogue/amenities/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET,"/api/v1/catalogue/amenities/*").hasAnyRole("HOST","ADMIN")
                        .requestMatchers(HttpMethod.GET,"/api/v1/catalogue/registration/*").hasRole("HOST")

                        .requestMatchers(HttpMethod.PATCH,"/api/v1/catalogue/properties/*/verification-status").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST,"/api/v1/catalogue/properties",
                                "/api/v1/catalogue/properties/*/basic-details",
                                "/api/v1/catalogue/properties/*/address",
                                "/api/v1/catalogue/properties/*/amenities",
                                "/api/v1/catalogue/properties/*/images").hasRole("HOST")
                        .requestMatchers(HttpMethod.DELETE,"/api/v1/catalogue/properties/registration/*",
                                "/api/v1/catalogue/properties/*").hasRole("HOST")
                        .requestMatchers(HttpMethod.PATCH,"/api/v1/catalogue/properties/*/type",
                                "/api/v1/catalogue/properties/*/basic-details",
                                "/api/v1/catalogue/properties/*/address","/api/v1/catalogue/properties/*/amenities","/api/v1/catalogue/properties/*/images","/api/v1/catalogue/properties/*/status").hasRole("HOST")
                        .requestMatchers(HttpMethod.GET,"/api/v1/catalogue/properties","/api/v1/catalogue/properties/*").hasRole("HOST")

                        .requestMatchers(HttpMethod.GET,"/api/v1/catalogue/public/rooms/*" ).permitAll()
                        .requestMatchers(HttpMethod.PATCH,"/api/v1/catalogue/rooms/*/verification-status").hasRole("ADMIN")

                        .requestMatchers(HttpMethod.POST,"/api/v1/catalogue/properties/*/rooms",
                                "/api/v1/catalogue/properties/*/rooms/*/basic-details",
                                "/api/v1/catalogue/properties/*/rooms/*/accommodations",
                                "/api/v1/catalogue/properties/*/rooms/*/amenities",
                                "/api/v1/catalogue/properties/*/rooms/*/images",
                                "/api/v1/catalogue/properties/*/rooms/*/prices").hasRole("HOST")

                        .requestMatchers(HttpMethod.PATCH,"/api/v1/catalogue/rooms/*/type",
                                "/api/v1/catalogue/rooms/*/basic-details",
                                "/api/v1/catalogue/rooms/*/accommodations",
                                "/api/v1/catalogue/rooms/*/amenities",
                                "/api/v1/catalogue/rooms/*/images",
                                "/api/v1/catalogue/rooms/*/prices",
                                "/api/v1/catalogue/rooms/*/active-status").hasRole("HOST")
                        .requestMatchers(HttpMethod.DELETE,"/api/v1/catalogue/room-registrations/*","/api/v1/catalogue/rooms/*").hasRole("HOST")
                        .requestMatchers(HttpMethod.GET,"/api/v1/catalogue/rooms/*").hasRole("HOST")
                        .requestMatchers(HttpMethod.POST,"/api/v1/images/upload").hasRole("HOST")
                        .requestMatchers(HttpMethod.DELETE,"/api/v1/images/delete").hasRole("HOST")
                        .anyRequest().authenticated())
                .exceptionHandling(exception->exception.authenticationEntryPoint(authException))
                .authenticationProvider(authenticationProvider())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration authenticationConfiguration){
        return authenticationConfiguration.getAuthenticationManager();
    }
}