package com.booking.booking.Util;

import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
public class PriceUtil implements IPriceUtil {

    private static final BigDecimal GST_LOW = BigDecimal.valueOf(5);
    private static final BigDecimal GST_HIGH = BigDecimal.valueOf(18);
    private static final BigDecimal GST_THRESHOLD = BigDecimal.valueOf(7500);
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);
    private static final BigDecimal CONVENIENCE_FEE = BigDecimal.valueOf(99);
    public static final double convenienceFee = 99;

    public BigDecimal round2Decimal(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal calculateAccommodationDecimal(int noOfRooms, double pricePerNight, long totalNights) {
        return round2Decimal(BigDecimal.valueOf(pricePerNight)
                .multiply(BigDecimal.valueOf(noOfRooms))
                .multiply(BigDecimal.valueOf(totalNights)));
    }

    public BigDecimal calculateGstDecimal(BigDecimal accommodationCost, BigDecimal gstPercentage) {
        return round2Decimal(accommodationCost.multiply(gstPercentage).divide(HUNDRED, 8, RoundingMode.HALF_UP));
    }

    @Override
    public double calculateTotalPayableAmount(double totalAccommodation, double totalGstAmount) {
        return round2Decimal(BigDecimal.valueOf(totalAccommodation)
                .add(BigDecimal.valueOf(totalGstAmount))
                .add(CONVENIENCE_FEE)).doubleValue();
    }

    @Override
    public double calculateRoomTotalAmount(int noOfRooms, double pricePerNight, long totalNights) {
        BigDecimal acc = calculateAccommodationDecimal(noOfRooms, pricePerNight, totalNights);
        BigDecimal gst = calculateGstDecimal(acc, BigDecimal.valueOf(getGstPercentage(pricePerNight)));
        return round2Decimal(acc.add(gst)).doubleValue();
    }

    @Override
    public double calculateAccommodationCost(int noOfRooms, double pricePerNight, long totalNights) {
        return calculateAccommodationDecimal(noOfRooms, pricePerNight, totalNights).doubleValue();
    }

    @Override
    public double calculateGstAmount(double accommodationCost, double pricePerNight) {
        BigDecimal gstPct = BigDecimal.valueOf(getGstPercentage(pricePerNight));
        return calculateGstDecimal(BigDecimal.valueOf(accommodationCost), gstPct).doubleValue();
    }

    @Override
    public double calculateGstAmountUsingCustomGst(double accommodationCost, double gstPercentage) {
        return calculateGstDecimal(BigDecimal.valueOf(accommodationCost), BigDecimal.valueOf(gstPercentage)).doubleValue();
    }

    @Override
    public double getGstPercentage(double pricePerNight) {
        return BigDecimal.valueOf(pricePerNight).compareTo(GST_THRESHOLD) > 0
                ? GST_HIGH.doubleValue()
                : GST_LOW.doubleValue();
    }

    @Override
    public double getConvenienceFee() {
        return convenienceFee;
    }
}
