package com.authService.authService.APIGateway;

import com.authService.authService.Enums.UserRolesEnums;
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
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserHeaderFilter implements HandlerFilterFunction<ServerResponse, ServerResponse>, Ordered {

    private final JwtUtil jwtUtil;
    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/register",
            "/api/login",
            "/api/v1/catalogue/public/",
            "/api/v1/bookings/availability/"
    );
    @Override
    public ServerResponse filter(ServerRequest request, HandlerFunction<ServerResponse> next) throws Exception {
        String path = request.path();
        boolean isPublic = PUBLIC_PATHS.stream().anyMatch(path::startsWith);
        if (isPublic) {
            return next.handle(request);
        }

        String authHeader = request.headers().firstHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            log.warn("Missing or malformed Authorization header for path: {}", request.path());
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("Missing Authorization header");
        }

        String token = authHeader.substring(7);

        if (!jwtUtil.validateJwt(token)) {
            log.warn("Invalid or expired JWT for path: {}", request.path());
            return ServerResponse.status(HttpStatus.UNAUTHORIZED).body("Invalid or expired token");
        }

        UUID userId = jwtUtil.extractUserId(token);
        UserRolesEnums role = jwtUtil.extractRole(token);

        log.info("Forwarding request for userId: {}, role: {}", userId, role);

        ServerRequest modifiedRequest = ServerRequest.from(request)
                .header("x-user-id", userId.toString())
                .header("x-user-role", role.name())
                .build();

        return next.handle(modifiedRequest);
    }

    @Override
    public int getOrder() {
        return 0;
    }
}