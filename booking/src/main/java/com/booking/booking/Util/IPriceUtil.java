package com.booking.booking.Util;

public interface IPriceUtil {

    public double calculateRoomTotalAmount(int noOfRooms, double pricePerNight, long totalNights);

    public double calculateTotalPayableAmount(double totalAccommodation,double totalGstAmount);

    public double getGstPercentage(double pricePerNight);

    public double calculateAccommodationCost(int noOfRooms, double pricePerNight, long totalNights);

    public double calculateGstAmount(double accommodationCost,double pricePerNight);

    public double getConvenienceFee();

    public double calculateGstAmountUsingCustomGst(double accommodationCost,double gstPercentage);

    }
