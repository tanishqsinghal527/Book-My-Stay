package com.authService.authService.Util;

import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

@Component
public class JwtUtil {

    @Value("${jwt.secret:hjgurthjghjiogtcrtfuyikonbgfftygh9iojougytf7uu09pojhukygiujiok}")
    private String secret;

    @Value("${jwt.expiration.ms:22323321}")
    private Long expiration;

    public boolean validateJwt(String token, UserDetails user) {
        try {
            Claims claims = extractClaims(token);
            String email = claims.get("email", String.class);
            Date exp = claims.getExpiration();
            return email != null
                    && email.equalsIgnoreCase(user.getUsername())
                    && exp != null
                    && exp.after(Date.from(Instant.now()));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean validateJwt(String token) {
        try {
            Date exp = extractExpiration(token);
            return exp != null && exp.after(Date.from(Instant.now()));
        } catch (Exception e) {
            return false;
        }
    }

    public String generateToken(UserEntity user) {
        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", user.getId().toString());
        claims.put("email", user.getEmail());
        claims.put("roles", user.getRoles());
        claims.put("firstName", user.getFirstName());
        claims.put("lastName", user.getLastName());
        claims.put("name", (user.getFirstName() + " " + user.getLastName()).trim());
        return createJwt(claims);
    }

    private String createJwt(Map<String, Object> claims) {
        return Jwts.builder()
                .claims(claims)
                .signWith(getSigningKey())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .issuedAt(new Date(System.currentTimeMillis()))
                .compact();
    }

    public UUID extractUserId(String token) {
        return UUID.fromString(extractClaims(token).get("userId").toString());
    }

    public List<UserRolesEnums> extractRoles(String token) {
        Object rolesObj = extractClaims(token).get("roles");
        List<UserRolesEnums> roles = new ArrayList<>();
        if (rolesObj instanceof List<?> list) {
            for (Object item : list) {
                if (item != null) {
                    roles.add(UserRolesEnums.valueOf(item.toString()));
                }
            }
        } else if (rolesObj != null) {
            roles.add(UserRolesEnums.valueOf(rolesObj.toString()));
        }
        return roles;
    }

    public UserRolesEnums extractRole(String token) {
        List<UserRolesEnums> roles = extractRoles(token);
        if (roles.contains(UserRolesEnums.ADMIN)) {
            return UserRolesEnums.ADMIN;
        }
        if (roles.contains(UserRolesEnums.HOST)) {
            return UserRolesEnums.HOST;
        }
        if (roles.contains(UserRolesEnums.GUEST)) {
            return UserRolesEnums.GUEST;
        }
        throw new IllegalArgumentException("JWT contains no valid roles");
    }

    public String extractEmail(String token) {
        Object email = extractClaims(token).get("email");
        return email != null ? email.toString() : null;
    }

    private Date extractExpiration(String token) {
        return extractClaims(token).getExpiration();
    }

    private SecretKey getSigningKey() {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(bytes);
    }

    private Claims extractClaims(String token) {
        return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();
    }
}
