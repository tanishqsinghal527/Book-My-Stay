package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageReqDTO;
import com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS.ValidateImageResDTO;
import com.airbnb.airbnb.Exceptions.Exception.DownstreamServiceException;
import com.airbnb.airbnb.Exceptions.Exception.NonRetryableEventException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Service
@Slf4j
public class ImageServiceGateway implements IImageServiceGateway {

    private final IImageGateway imageGateway;

    public ImageServiceGateway(@Value("${image.service.url:http://localhost:8083}") String imageServiceUrl) {
        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        String baseUrl = imageServiceUrl.endsWith("/") ? imageServiceUrl : imageServiceUrl + "/";
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        this.imageGateway = retrofit.create(IImageGateway.class);
    }

    @Override
    public ValidateImageResDTO validateImageAndPublicId(String imageURL, String publicId) {
        return validateImageAndPublicId(imageURL, publicId, null, null);
    }

    @Override
    public ValidateImageResDTO validateImageAndPublicId(String imageURL, String publicId, String uploadId, String uploadType) {
        ValidateImageReqDTO dto = ValidateImageReqDTO.builder()
                .imageUrl(imageURL)
                .publicId(publicId)
                .uploadId(uploadId)
                .uploadType(uploadType)
                .build();
        Call<ValidateImageResDTO> res = imageGateway.validateImageAndPublicId(dto);
        try {
            Response<ValidateImageResDTO> response = res.execute();
            if (response.isSuccessful() && response.body() != null) {
                return response.body();
            }
            String errorBody = response.errorBody() != null ? response.errorBody().string() : "";
            log.error("ImageService validation failed with HTTP {}: {}", response.code(), errorBody);
            throw new DownstreamServiceException("ImageService validation unavailable (HTTP " + response.code() + ")");
        } catch (DownstreamServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error calling ImageService validate", e);
            throw new DownstreamServiceException("Error calling ImageService for validation", e);
        }
    }

    @Override
    public void deleteImageByPublicId(String publicId) {
        if (publicId == null || publicId.isBlank()) {
            throw new NonRetryableEventException("publicId cannot be null or blank");
        }
        Call<ResponseBody> call = imageGateway.deleteImage(publicId);
        try {
            Response<ResponseBody> response = call.execute();
            if (response.isSuccessful()) {
                log.info("Deleted image publicId={} from ImageService", publicId);
                return;
            }
            if (response.code() == 404) {
                log.info("Image publicId={} already deleted in ImageService (404)", publicId);
                return;
            }
            String errorBody = response.errorBody() != null ? response.errorBody().string() : "";
            log.error("ImageService delete failed for publicId={} with HTTP {}: {}", publicId, response.code(), errorBody);
            if (response.code() >= 400 && response.code() < 500 && response.code() != 408 && response.code() != 429) {
                throw new NonRetryableEventException("ImageService rejected deletion for publicId=" + publicId + " (HTTP " + response.code() + ")");
            }
            throw new DownstreamServiceException("ImageService failed to delete publicId=" + publicId + " (HTTP " + response.code() + ")");
        } catch (NonRetryableEventException | DownstreamServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error calling ImageService delete for publicId={}", publicId, e);
            throw new DownstreamServiceException("Error calling ImageService delete for publicId=" + publicId, e);
        }
    }
}
