package com.booking.booking.Exceptions;

public class InvalidBookingException extends RuntimeException{

    public InvalidBookingException(String message){
        super(message);
    }
}
