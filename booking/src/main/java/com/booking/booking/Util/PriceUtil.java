package com.booking.booking.Util;

import org.springframework.stereotype.Service;

@Service
public class PriceUtil implements IPriceUtil {

    private final static double gst1=5;
    private final static double gst2=18;
    public final static double convenienceFee=99;

    // totalAmount is sum of all roomTotalAmount
    @Override
    public double calculateTotalPayableAmount(double totalAccommodation,double totalGstAmount){
        return totalAccommodation + convenienceFee+totalGstAmount;
    }

    @Override
    public double calculateRoomTotalAmount(int noOfRooms, double pricePerNight, long totalNights) {
        double accommodationCost = calculateAccommodationCost(noOfRooms, pricePerNight, totalNights);
        double gstAmount = calculateGstAmount(accommodationCost, pricePerNight);
        return accommodationCost + gstAmount;
    }

    @Override
    public double calculateAccommodationCost(int noOfRooms, double pricePerNight, long totalNights){
        return noOfRooms * pricePerNight * totalNights;
    }

    @Override
    public double calculateGstAmount(double accommodationCost,double pricePerNight){
        double gstPercentage=getGstPercentage(pricePerNight);
        return (accommodationCost * gstPercentage) / 100;
    }

    @Override
    public double calculateGstAmountUsingCustomGst(double accommodationCost,double gstPercentage){
        return (accommodationCost * gstPercentage) / 100;
    }

    @Override
    public double getGstPercentage(double pricePerNight){
        double gstPercentage=gst1;
        if(pricePerNight>7500){
            gstPercentage=gst2;
        }
        return gstPercentage;
    }

    @Override
    public double getConvenienceFee(){
        return this.convenienceFee;
    }
}
