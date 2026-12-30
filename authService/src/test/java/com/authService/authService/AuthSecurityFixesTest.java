package com.authService.authService;

import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class AuthSecurityFixesTest {

    @Test
    void jwtSelectsHighestPrivilegeRoleForPromotedHost() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "hjgurthjghjiogtcrtfuyikonbgfftygh9iojougytf7uu09pojhukygiujiok");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3600000L);

        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .firstName("Riya")
                .lastName("Verma")
                .email("riya@example.com")
                .roles(List.of(UserRolesEnums.GUEST, UserRolesEnums.HOST))
                .build();

        String token = jwtUtil.generateToken(user);
        assertEquals(UserRolesEnums.HOST, jwtUtil.extractRole(token));
        assertEquals(List.of(UserRolesEnums.GUEST, UserRolesEnums.HOST), jwtUtil.extractRoles(token));
        assertTrue(jwtUtil.validateJwt(token));
        assertFalse(jwtUtil.validateJwt("not-a-jwt"));
    }
}
