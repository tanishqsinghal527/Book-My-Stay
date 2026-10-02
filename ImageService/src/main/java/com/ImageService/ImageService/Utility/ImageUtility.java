package com.ImageService.ImageService.Utility;

import com.ImageService.ImageService.Exceptions.HashCalculationException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.security.MessageDigest;

@Service
public class ImageUtility implements IImageUtility {

    @Override
    public String calculateHash(MultipartFile file){
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            byte[] hashBytes = digest.digest(file.getBytes());

            StringBuilder hexString = new StringBuilder();

            for (byte b : hashBytes) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        }
        catch (Exception e){
            throw new HashCalculationException("Error occured while calculating image hash");
        }


    }
}
