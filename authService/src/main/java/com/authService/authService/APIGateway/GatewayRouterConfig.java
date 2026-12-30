package com.authService.authService.APIGateway;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;

@Configuration
@RequiredArgsConstructor
public class GatewayRouterConfig {

    private final UserHeaderFilter userHeaderFilter;

    @Value("${booking.service.url:http://localhost:8082}")
    private String bookingServiceUrl;

    @Value("${catalogue.service.url:http://localhost:8081}")
    private String catalogueServiceUrl;

    @Value("${image.service.url:http://localhost:8083}")
    private String imageServiceUrl;

    @Bean
    public RouterFunction<ServerResponse> bookingServiceRoute() {
        return GatewayRouterFunctions.route("Booking-Service")
                .route(RequestPredicates.path("/api/v1/bookings/**"), HandlerFunctions.http())
                .before(uri(bookingServiceUrl))
                .filter(userHeaderFilter)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> catalogueServiceRoute() {
        return GatewayRouterFunctions.route("Catalogue-Service")
                .route(RequestPredicates.path("/api/v1/catalogue/**"), HandlerFunctions.http())
                .before(uri(catalogueServiceUrl))
                .filter(userHeaderFilter)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> imageServiceRoute() {
        return GatewayRouterFunctions.route("image-Service")
                .route(RequestPredicates.path("/api/v1/images/**"), HandlerFunctions.http())
                .before(uri(imageServiceUrl))
                .filter(userHeaderFilter)
                .build();
    }
}