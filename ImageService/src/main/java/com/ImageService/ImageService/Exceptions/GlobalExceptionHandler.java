package com.ImageService.ImageService.Exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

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
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(message);

    }
}
