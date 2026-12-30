package com.ImageService.ImageService.Controllers;

import com.ImageService.ImageService.DTO.UploadImageReqDTO;
import com.ImageService.ImageService.DTO.UploadImageResDTO;
import com.ImageService.ImageService.DTO.ValidateImageReqDTO;
import com.ImageService.ImageService.DTO.ValidateImageResDTO;
import com.ImageService.ImageService.Service.IImageService;
import com.ImageService.ImageService.Service.IValidateService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/images")
@RequiredArgsConstructor
public class ImageController {

    private final IImageService imageService;
    private final IValidateService validateService;

    @PostMapping("/upload")
    public ResponseEntity<?> uploadImage(@ModelAttribute UploadImageReqDTO dto){
        UploadImageResDTO data=imageService.uploadImage(dto);
        return ResponseEntity.status(HttpStatus.OK).body(data);
    }

    @DeleteMapping("/delete")
    public ResponseEntity<?> deleteImage(@RequestParam("publicId") String publicId){
        Map data=imageService.deleteImage(publicId);
        return ResponseEntity.status(HttpStatus.OK).body(data);
    }

    @PostMapping("/internal/validate")
    public ValidateImageResDTO valideImageUrlAndPublicid(@RequestBody ValidateImageReqDTO dto){
        return validateService.valideImageUrlAndPublicid(dto.getImageUrl(), dto.getPublicId(), dto.getUploadId(), dto.getUploadType());
    }


}
