package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import okhttp3.OkHttpClient;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Service
public class ImageServiceGateway implements IImageServiceGateway {

    @Override
    public ValidateImageResDTO validateImageAndPublicId(String imageURL, String publicId) {
        ValidateImageReqDTO dto = ValidateImageReqDTO.builder()
                .imageUrl(imageURL)
                .publicId(publicId)
                .build();
        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("http://localhost:8083")
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        IImageGateway imageGateway = retrofit.create(IImageGateway.class);
        Call<ValidateImageResDTO> res = imageGateway.validateImageAndPublicId(dto);
        try {
            return res.execute().body();
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
}
