package com.ImageService.ImageService.Service;

import com.ImageService.ImageService.DTO.UploadImageResDTO;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

public interface IImageService {

    public UploadImageResDTO uploadImage(MultipartFile multipartFile);

    public Map deleteImage(String publicId);
}
