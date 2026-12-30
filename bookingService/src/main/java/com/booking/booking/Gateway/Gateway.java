package com.booking.booking.Gateway;

import com.booking.booking.DTO.PropertyResDTO;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

import java.io.EOFException;
import java.util.UUID;

@Service
@Slf4j
public class Gateway implements IGateway{

    private final IPropertyGateway propertyGateway;

    public Gateway(@Value("${catalogue.service.url:http://localhost:8081}") String catalogueServiceUrl) {
        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        String baseUrl = catalogueServiceUrl.endsWith("/") ? catalogueServiceUrl : catalogueServiceUrl + "/";
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        this.propertyGateway = retrofit.create(IPropertyGateway.class);
    }

    @Override
    public PropertyResDTO getPropertyById(UUID propertyId){
        Call<PropertyResDTO> res = propertyGateway.getPropertyById(propertyId);
        try {
            Response<PropertyResDTO> response = res.execute();
            if (response.code() == 404) {
                return null;
            }
            if (!response.isSuccessful()) {
                log.error("CatalogueService call failed with status {} for propertyId {}", response.code(), propertyId);
                throw new RuntimeException("CatalogueService unavailable (HTTP " + response.code() + ")");
            }
            return response.body();
        } catch (EOFException e) {
            return null;
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to fetch property {} from CatalogueService", propertyId, e);
            throw new RuntimeException("Failed to fetch property from CatalogueService", e);
        }
    }
}
