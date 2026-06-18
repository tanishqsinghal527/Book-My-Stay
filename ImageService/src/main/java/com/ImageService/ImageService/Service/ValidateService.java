package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.ValidateImageResDTO;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;

@Service
public class ValidateService  implements IValidateService{

        @Value("${CloudinaryCloudName}")
        private String cloudName;

        @Value("${CloudinaryApiKey}")
        private String apiKey;

        @Value("${CloudinaryApiSecret}")
        private String apiSecret;

        @Override
        public ValidateImageResDTO valideImageUrlAndPublicid(String imageUrl, String publicId){
            boolean isImageExist=validateImageURL(imageUrl);
            boolean isPublicIdExist=validatePublicId(publicId);
            boolean isExist=true;
            String message;
            if(!isImageExist && !isPublicIdExist){
                isExist=false;
                message="Both publicId and ImageUrl doesn't exist in cloudinary";
            }else if(!isImageExist){
                isExist=false;
                message="ImageUrl doesn't exist in cloudinary";
            }else if(!isPublicIdExist){
                isExist=false;
                message="Both publicId doesn't exist in cloudinary";
            }else{
                message = "both exist in the cloudinary";
            }
            return ValidateImageResDTO.builder()
                    .isExist(isExist)
                    .message(message)
                    .build();
        }

        private boolean validatePublicId(String publicId) {
            try {
                String url = "https://api.cloudinary.com/v1_1/" + cloudName + "/resources/image/upload/" + publicId;

                RestTemplate restTemplate = new RestTemplate();

                // Cloudinary uses HTTP Basic Auth
                HttpHeaders headers = new HttpHeaders();
                String auth = apiKey + ":" + apiSecret;
                String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
                headers.set("Authorization", "Basic " + encodedAuth);

                HttpEntity<String> entity = new HttpEntity<>(headers);
                ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

                return response.getStatusCode() == HttpStatus.OK; // asset exists

            } catch (HttpClientErrorException.NotFound e) {
                return false; // asset does not exist
            } catch (Exception e) {
                throw new RuntimeException("Cloudinary API check failed");
            }
        }

    private boolean validateImageURL(String imageUrl) {
        try {
            RestTemplate restTemplate = new RestTemplate();
            ResponseEntity<String> response = restTemplate.exchange(
                    imageUrl, HttpMethod.GET, HttpEntity.EMPTY, String.class
            );
            return response.getStatusCode() == HttpStatus.OK;

        } catch (HttpClientErrorException.NotFound e) {
            return false; // Image does not exist
        } catch (Exception e) {
            throw new RuntimeException("Failed to check image existence");
        }
    }
}
