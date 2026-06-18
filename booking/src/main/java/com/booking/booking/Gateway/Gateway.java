package com.booking.booking.Gateway;

import com.booking.booking.DTO.PropertyResDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.*;

import okhttp3.OkHttpClient;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;


import java.util.UUID;

@Service
@RequiredArgsConstructor
public class Gateway implements IGateway{

    @Override
    public PropertyResDTO getPropertyById(UUID propertyId){
        OkHttpClient.Builder httpClient=new OkHttpClient.Builder();
        ObjectMapper mapper=new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        Retrofit retrofit=new Retrofit.Builder()
                .baseUrl("http://localhost:8081")
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        IPropertyGateway propertyGateway=retrofit.create(IPropertyGateway.class);
        Call<PropertyResDTO> res= propertyGateway.getPropertyById(propertyId);
        try {
            PropertyResDTO dto=res.execute().body();
            return dto;
        }catch (Exception e){
            e.printStackTrace();
        }
        return null;
    }
}
