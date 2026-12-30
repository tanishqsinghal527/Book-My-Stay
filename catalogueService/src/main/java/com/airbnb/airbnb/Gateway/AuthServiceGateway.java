package com.airbnb.airbnb.Gateway;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

import java.time.Duration;
import java.util.UUID;

@Service
@Slf4j
public class AuthServiceGateway {

    private static final String HOST_NAME_KEY_PREFIX = "REDIS:HOST:NAME:";

    private final IAuthGateway authGateway;
    private final RedisTemplate<String, String> redisTemplate;
    private final String internalServiceKey;

    public AuthServiceGateway(
            @Value("${auth.service.url:http://localhost:8080}") String authServiceUrl,
            @Value("${internal.service.key:local-dev-internal-key}") String internalServiceKey,
            RedisTemplate<String, String> redisTemplate) {
        this.internalServiceKey = internalServiceKey;
        this.redisTemplate = redisTemplate;
        OkHttpClient client = new OkHttpClient.Builder().build();
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        String baseUrl = authServiceUrl.endsWith("/") ? authServiceUrl : authServiceUrl + "/";
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(client)
                .build();
        this.authGateway = retrofit.create(IAuthGateway.class);
    }

    public String getHostDisplayName(UUID hostId) {
        if (hostId == null) {
            return null;
        }
        String cacheKey = HOST_NAME_KEY_PREFIX + hostId;
        try {
            String cached = redisTemplate.opsForValue().get(cacheKey);
            if (cached != null && !cached.isBlank()) {
                return cached;
            }
        } catch (Exception e) {
            log.warn("Redis read failed for host name {}: {}", hostId, e.getMessage());
        }
        try {
            Response<IAuthGateway.InternalUserSummaryDTO> response =
                    authGateway.getUserSummary(internalServiceKey, hostId).execute();
            if (response.isSuccessful() && response.body() != null && response.body().getDisplayName() != null) {
                String displayName = response.body().getDisplayName().trim();
                try {
                    redisTemplate.opsForValue().set(cacheKey, displayName, Duration.ofHours(6));
                } catch (Exception e) {
                    log.warn("Redis write failed for host name {}: {}", hostId, e.getMessage());
                }
                return displayName;
            }
            log.warn("AuthService host lookup returned HTTP {} for hostId {}", response.code(), hostId);
        } catch (Exception e) {
            log.warn("Failed to fetch host display name from AuthService for hostId {}: {}", hostId, e.getMessage());
        }
        return null;
    }
}
