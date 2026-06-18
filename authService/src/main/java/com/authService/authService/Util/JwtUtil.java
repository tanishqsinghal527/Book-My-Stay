package com.authService.authService.Util;

import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;


@Component
public class JwtUtil {

    private final String secret="hjgurthjghjiogtcrtfuyikonbgfftygh9iojougytf7uu09pojhukygiujiok";
    private final Long expiration=22323321L;


    public boolean validateJwt(String token, UserDetails user){
        String email=extractEmail(token);
        Date expiration=extractExpiration(token);
        return email.equals(user.getUsername()) && expiration.after(Date.from(Instant.now()));
    }

    // NEW — for gateway filter, no UserDetails needed
    public boolean validateJwt(String token) {
        try {
            Date expiration = extractExpiration(token);
            return expiration.after(Date.from(Instant.now()));
        } catch (Exception e) {
            return false;
        }
    }


    public String generateToken(UserEntity user){
        Map<String, Object> claims=new HashMap<>();
        claims.put("userId", user.getId());
        claims.put("email",user.getEmail());
        claims.put("roles",user.getRoles());
        claims.put("firstName",user.getFirstName());
        claims.put("lastName",user.getLastName());
        claims.put("name", user.getFirstName() + " " + user.getLastName());
        return createJwt(claims);
    }

    private String createJwt(Map<String, Object> claims){
        return Jwts.builder()
                .claims(claims)
                .signWith(getSigningKey())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .issuedAt(new Date(System.currentTimeMillis()))
                .compact();
    }
    public UUID extractUserId(String token){
        return UUID.fromString(extractClaims(token).get("userId").toString());
    }

    public UserRolesEnums extractRole(String token){
        Object rolesObj = extractClaims(token).get("roles");

        String roleStr;
        if (rolesObj instanceof List<?> list) {
            // stored as ["GUEST"] — take first element
            roleStr = list.get(0).toString();
        } else {
            // stored as plain string "GUEST"
            roleStr = rolesObj.toString();
        }

        return UserRolesEnums.valueOf(roleStr);
    }

    public String extractEmail(String token){
        return extractClaims(token).get("email").toString();
    }

    private Date extractExpiration(String token){
        return extractClaims(token).getExpiration();
    }

    private SecretKey getSigningKey(){
        byte [] bytes=secret.getBytes(StandardCharsets.UTF_8);
        return Keys.hmacShaKeyFor(bytes);
    }

    private Claims extractClaims(String token){
        return Jwts.parser().verifyWith(getSigningKey()).build().parseSignedClaims(token).getPayload();    }
}
