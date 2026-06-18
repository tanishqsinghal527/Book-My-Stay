package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Enums.ActiveStatusEnums;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import okhttp3.OkHttpClient;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

import java.util.UUID;

@Service
public class BookingServiceGateway implements IBookingServiceGateway{

    @Override
    public String addRoomsForAvailability(BookingServiceKafkaEvent event) {
        OkHttpClient.Builder httpClient=new OkHttpClient.Builder();
        ObjectMapper mapper=new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        Retrofit retrofit=new Retrofit.Builder()
                .baseUrl("http://localhost:8082")
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        IBookingGateway bookingGateway=retrofit.create(IBookingGateway.class);
        Call<String> res= bookingGateway.addRoomsForAvailability(event);
        try {
            return res.execute().body();
        }catch (Exception e){
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public String deleteRoomFromAvailability(BookingServiceKafkaEvent event) {
        OkHttpClient.Builder httpClient=new OkHttpClient.Builder();
        ObjectMapper mapper=new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        Retrofit retrofit=new Retrofit.Builder()
                .baseUrl("http://localhost:8082")
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        IBookingGateway bookingGateway=retrofit.create(IBookingGateway.class);
        Call<String> res= bookingGateway.deleteRoomFromAvailability(event);
        try {
            return res.execute().body();
        }catch (Exception e){
            e.printStackTrace();
        }
        return null;
    }

    @Override
    public String changeAvailabilityStatus(BookingServiceKafkaEvent event){
        OkHttpClient.Builder httpClient=new OkHttpClient.Builder();
        ObjectMapper mapper=new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        Retrofit retrofit=new Retrofit.Builder()
                .baseUrl("http://localhost:8082")
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        IBookingGateway bookingGateway=retrofit.create(IBookingGateway.class);
        Call<String> res= bookingGateway.changeAvailabilityStatus(event);
        try {
            return res.execute().body();
        }catch (Exception e){
            e.printStackTrace();
        }
        return null;
    }
}
