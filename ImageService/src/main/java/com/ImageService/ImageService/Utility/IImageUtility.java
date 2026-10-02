package com.ImageService.ImageService.Utility;

import org.springframework.web.multipart.MultipartFile;

public interface IImageUtility {

    public String calculateHash(MultipartFile file);
}
