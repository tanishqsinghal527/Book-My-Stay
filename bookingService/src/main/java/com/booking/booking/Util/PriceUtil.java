package com.booking.booking.Util;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PriceUtil implements IPriceUtil {

    private final static double gst1 = 5;
    private final static double gst2 = 18;
    public final static double convenienceFee = 99;

    private double round2(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    @Override
    public double calculateTotalPayableAmount(double totalAccommodation, double totalGstAmount) {
        return round2(totalAccommodation + convenienceFee + totalGstAmount);
    }

    @Override
    public double calculateRoomTotalAmount(int noOfRooms, double pricePerNight, long totalNights) {
        double accommodationCost = calculateAccommodationCost(noOfRooms, pricePerNight, totalNights);
        double gstAmount = calculateGstAmount(accommodationCost, pricePerNight);
        return round2(accommodationCost + gstAmount);
    }

    @Override
    public double calculateAccommodationCost(int noOfRooms, double pricePerNight, long totalNights) {
        return round2(noOfRooms * pricePerNight * totalNights);
    }

    @Override
    public double calculateGstAmount(double accommodationCost, double pricePerNight) {
        double gstPercentage = getGstPercentage(pricePerNight);
        return round2((accommodationCost * gstPercentage) / 100.0);
    }

    @Override
    public double calculateGstAmountUsingCustomGst(double accommodationCost, double gstPercentage) {
        return round2((accommodationCost * gstPercentage) / 100.0);
    }

    @Override
    public double getGstPercentage(double pricePerNight) {
        return pricePerNight > 7500 ? gst2 : gst1;
    }

    @Override
    public double getConvenienceFee() {
        return convenienceFee;
    }
}
