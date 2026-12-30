package com.airbnb.airbnb.Gateway;

import lombok.*;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Path;

import java.util.UUID;

public interface IAuthGateway {

    @GET("/api/v1/internal/users/{userId}")
    Call<InternalUserSummaryDTO> getUserSummary(
            @Header("x-internal-service-key") String internalServiceKey,
            @Path("userId") UUID userId);

    @Getter
    @Setter
    @AllArgsConstructor
    @NoArgsConstructor
    @Builder
    class InternalUserSummaryDTO {
        private UUID userId;
        private String displayName;
    }
}
