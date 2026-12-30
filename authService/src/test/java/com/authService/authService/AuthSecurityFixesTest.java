package com.authService.authService;

import com.authService.authService.APIGateway.UserHeaderFilter;
import com.authService.authService.DTOS.RegisterUserReqDTO;
import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Exceptions.InvalidException;
import com.authService.authService.Repositories.UserRepo;
import com.authService.authService.Service.RegisterService;
import com.authService.authService.Util.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthSecurityFixesTest {

    private JwtUtil createJwtUtil() {
        JwtUtil jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "hjgurthjghjiogtcrtfuyikonbgfftygh9iojougytf7uu09pojhukygiujiok");
        ReflectionTestUtils.setField(jwtUtil, "expiration", 3600000L);
        return jwtUtil;
    }

    @Test
    void jwtSelectsHighestPrivilegeRoleForPromotedHost() {
        JwtUtil jwtUtil = createJwtUtil();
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

    @Test
    void duplicateRegistrationMapsToConflictAndNormalizesEmailWithLocaleRoot() {
        UserRepo userRepo = mock(UserRepo.class);
        PasswordEncoder encoder = mock(PasswordEncoder.class);
        RegisterService service = new RegisterService(userRepo, encoder, createJwtUtil(), mock(AuthenticationManager.class));

        java.util.Locale originalLocale = java.util.Locale.getDefault();
        try {
            // Turkish locale turns 'I'.toLowerCase() into dotless 'ı' unless Locale.ROOT is used (A01)
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("tr-TR"));
            when(userRepo.findByEmail("irina@example.com")).thenReturn(Optional.empty());
            when(encoder.encode("secret123")).thenReturn("hashed");
            when(userRepo.saveAndFlush(any(UserEntity.class))).thenThrow(new DataIntegrityViolationException("uk_user_email"));

            RegisterUserReqDTO dto = RegisterUserReqDTO.builder()
                    .firstName("Irina").lastName("Verma").email("  IRINA@Example.COM ")
                    .password("secret123").build();

            assertThrows(com.authService.authService.Exceptions.ConflictException.class, () -> service.registerUser(dto));
            verify(userRepo).findByEmail("irina@example.com");

            // HTTP handler maps ConflictException -> 409 and InvalidException -> 400 (A01)
            com.authService.authService.Exceptions.GlobalExceptionHandler handler =
                    new com.authService.authService.Exceptions.GlobalExceptionHandler();
            assertEquals(HttpStatus.CONFLICT, handler.handleConflictException(
                    new com.authService.authService.Exceptions.ConflictException("dup")).getStatusCode());
            assertEquals(HttpStatus.BAD_REQUEST, handler.handleInvalidException(
                    new com.authService.authService.Exceptions.InvalidException("bad")).getStatusCode());

            // Unrelated DataIntegrityViolationException must NOT be mislabeled as duplicate email
            when(userRepo.saveAndFlush(any(UserEntity.class)))
                    .thenThrow(new DataIntegrityViolationException("column password cannot be null"));
            assertThrows(DataIntegrityViolationException.class, () -> service.registerUser(dto));
        } finally {
            java.util.Locale.setDefault(originalLocale);
        }
    }

    @Test
    void removeRolePreventsRemovingLastRemainingRole() {
        UserRepo userRepo = mock(UserRepo.class);
        RegisterService service = new RegisterService(userRepo, mock(PasswordEncoder.class),
                createJwtUtil(), mock(AuthenticationManager.class));

        UserEntity user = UserEntity.builder()
                .id(UUID.randomUUID())
                .email("onlyguest@example.com")
                .roles(new ArrayList<>(List.of(UserRolesEnums.GUEST)))
                .build();
        when(userRepo.findByEmailForUpdate("onlyguest@example.com")).thenReturn(Optional.of(user));

        assertThrows(InvalidException.class,
                () -> service.removeRole("onlyguest@example.com", UserRolesEnums.GUEST));
    }

    @Test
    void gatewayFilterUsesLiveDbRolesStripsSpoofedHeadersAndBlocksInternalPaths() throws Exception {
        JwtUtil jwtUtil = createJwtUtil();
        UserRepo userRepo = mock(UserRepo.class);
        UserHeaderFilter filter = new UserHeaderFilter(jwtUtil, userRepo);

        UUID userId = UUID.randomUUID();
        // Token still says GUEST, but DB revoked/promoted user to HOST
        UserEntity staleUser = UserEntity.builder().id(userId).email("u@example.com")
                .roles(List.of(UserRolesEnums.GUEST)).build();
        UserEntity liveUser = UserEntity.builder().id(userId).email("u@example.com")
                .roles(List.of(UserRolesEnums.GUEST, UserRolesEnums.HOST)).build();
        String token = jwtUtil.generateToken(staleUser);
        when(userRepo.findById(userId)).thenReturn(Optional.of(liveUser));

        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/api/v1/bookings/my");
        req.addHeader("Authorization", "Bearer " + token);
        req.addHeader("x-user-id", UUID.randomUUID().toString());
        req.addHeader("x-user-role", "ADMIN");
        ServerRequest serverReq = ServerRequest.create(req, List.of());

        AtomicReference<ServerRequest> forwarded = new AtomicReference<>();
        HandlerFunction<ServerResponse> next = r -> {
            forwarded.set(r);
            return ServerResponse.ok().build();
        };

        ServerResponse resp = filter.filter(serverReq, next);
        assertEquals(HttpStatus.OK, resp.statusCode());
        assertEquals(userId.toString(), forwarded.get().headers().firstHeader("x-user-id"));
        assertEquals("HOST", forwarded.get().headers().firstHeader("x-user-role"));
        assertEquals("GUEST,HOST", forwarded.get().headers().firstHeader("x-user-roles"));

        // Internal path blocked
        MockHttpServletRequest internalReq = new MockHttpServletRequest("GET", "/api/v1/catalogue/internal/properties/123");
        ServerResponse internalResp = filter.filter(ServerRequest.create(internalReq, List.of()), next);
        assertEquals(HttpStatus.FORBIDDEN, internalResp.statusCode());

        // Revoked user (no roles) rejected immediately
        when(userRepo.findById(userId)).thenReturn(Optional.of(UserEntity.builder().id(userId).roles(List.of()).build()));
        ServerResponse revokedResp = filter.filter(serverReq, next);
        assertEquals(HttpStatus.UNAUTHORIZED, revokedResp.statusCode());
    }
}
