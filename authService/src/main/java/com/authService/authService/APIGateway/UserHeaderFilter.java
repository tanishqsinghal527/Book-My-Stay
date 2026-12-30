package com.authService.authService.APIGateway;

import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Repositories.UserRepo;
import com.authService.authService.Util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.function.HandlerFilterFunction;
import org.springframework.web.servlet.function.HandlerFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserHeaderFilter implements HandlerFilterFunction<ServerResponse, ServerResponse>, Ordered {

    private final JwtUtil jwtUtil;
    private final UserRepo userRepo;
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/v1/register",
            "/api/v1/login",
            "/api/v1/catalogue/public/",
            "/api/v1/bookings/availability/",
            "/api/v1/bookings/calculate"
    );

    private UserRolesEnums highestRole(List<UserRolesEnums> roles) {
        if (roles.contains(UserRolesEnums.ADMIN)) {
            return UserRolesEnums.ADMIN;
        }
        if (roles.contains(UserRolesEnums.HOST)) {
            return UserRolesEnums.HOST;
        }
        if (roles.contains(UserRolesEnums.GUEST)) {
            return UserRolesEnums.GUEST;
        }
        return null;
    }

    private ServerRequest.Builder stripIdentityHeaders(ServerRequest request) {
        return ServerRequest.from(request)
                .headers(headers -> {
                    headers.remove("x-user-id");
                    headers.remove("x-user-role");
                    headers.remove("x-user-roles");
                    headers.remove("X-User-Id");
                    headers.remove("X-User-Role");
                    headers.remove("X-User-Roles");
                });
    }

    @Override
    public ServerResponse filter(ServerRequest request, HandlerFunction<ServerResponse> next) throws Exception {
        String path = request.path();

        if (path.contains("/internal/")) {
            log.warn("Blocked external gateway access to internal path: {}", path);
            return ServerResponse.status(HttpStatus.FORBIDDEN).body("Internal endpoint cannot be accessed via gateway");
        }

        boolean isPublic = PUBLIC_PATHS.stream().anyMatch(path::startsWith);
        if (isPublic) {
            return next.handle(stripIdentityHeaders(request).build());
        }

        String authHeader = request.headers().firstHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or malformed Authorization header for path: {}", path);
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("Missing Authorization header");
        }

        String token = authHeader.substring(7).trim();
        if (!jwtUtil.validateJwt(token)) {
            log.warn("Invalid or expired JWT for path: {}", path);
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
        }

        UUID userId = jwtUtil.extractUserId(token);
        Optional<UserEntity> userOpt = userRepo.findById(userId);
        if (userOpt.isEmpty() || userOpt.get().getRoles() == null || userOpt.get().getRoles().isEmpty()) {
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("User account unavailable or has no roles");
        }
        // Always propagate live authoritative DB roles so promotions/revocations apply immediately (A02)
        List<UserRolesEnums> allRoles = userOpt.get().getRoles().stream().distinct().toList();
        UserRolesEnums primaryRole = highestRole(allRoles);
        if (primaryRole == null) {
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("User has no valid role");
        }
        String rolesHeader = allRoles.stream().map(Enum::name).collect(Collectors.joining(","));

        ServerRequest modifiedRequest = stripIdentityHeaders(request)
                .header("x-user-id", userId.toString())
                .header("x-user-role", primaryRole.name())
                .header("x-user-roles", rolesHeader)
                .build();

        return next.handle(modifiedRequest);
    }

    @Override
    public int getOrder() {
        return 0;
    }
}