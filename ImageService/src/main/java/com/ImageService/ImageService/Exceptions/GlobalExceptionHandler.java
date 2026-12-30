package com.ImageService.ImageService.Exceptions;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(HashCalculationException.class)
    public ResponseEntity<String> handleHashCalculationException(HashCalculationException exception){
        String message=exception.getMessage();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(message);

    }
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<String> handleNotFoundException(NotFoundException exception){
        String message=exception.getMessage();
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(message);

    }
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<String> handleMaxSize(MaxUploadSizeExceededException exception){
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("Uploaded image exceeds the maximum allowed size of 10MB");
    }
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<String> handleConflict(DataIntegrityViolationException exception){
        return ResponseEntity.status(HttpStatus.CONFLICT).body("Image conflict with an existing record");
    }
}
