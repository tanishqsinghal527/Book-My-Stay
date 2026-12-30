package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Service
@Slf4j
public class ImageServiceGateway implements IImageServiceGateway {

    private final IImageGateway imageGateway;

    public ImageServiceGateway() {
        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("http://localhost:8083")
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        this.imageGateway = retrofit.create(IImageGateway.class);
    }

    @Override
    public ValidateImageResDTO validateImageAndPublicId(String imageURL, String publicId) {
        ValidateImageReqDTO dto = ValidateImageReqDTO.builder()
                .imageUrl(imageURL)
                .publicId(publicId)
                .build();
        Call<ValidateImageResDTO> res = imageGateway.validateImageAndPublicId(dto);
        try {
            Response<ValidateImageResDTO> response = res.execute();
            if (response.isSuccessful()) {
                return response.body();
            }
            log.error("ImageService validation failed with status {}", response.code());
        } catch (Exception e) {
            log.error("Error calling ImageService", e);
        }
        return null;
    }
}
