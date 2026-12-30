package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Service
@Slf4j
public class BookingServiceGateway implements IBookingServiceGateway{

    private final IBookingGateway bookingGateway;

    public BookingServiceGateway() {
        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl("http://localhost:8082")
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        this.bookingGateway = retrofit.create(IBookingGateway.class);
    }

    private String executeCall(Call<ResponseBody> call) {
        try {
            Response<ResponseBody> response = call.execute();
            if (response.isSuccessful() && response.body() != null) {
                return response.body().string();
            }
            if (response.errorBody() != null) {
                log.error("BookingService call failed with status {}: {}", response.code(), response.errorBody().string());
            } else {
                log.error("BookingService call failed with status {}", response.code());
            }
        } catch (Exception e) {
            log.error("Error calling BookingService", e);
        }
        return null;
    }

    @Override
    public String addRoomsForAvailability(BookingServiceKafkaEvent event) {
        return executeCall(bookingGateway.addRoomsForAvailability(event));
    }

    @Override
    public String deleteRoomFromAvailability(BookingServiceKafkaEvent event) {
        return executeCall(bookingGateway.deleteRoomFromAvailability(event));
    }

    @Override
    public String changeAvailabilityStatus(BookingServiceKafkaEvent event){
        return executeCall(bookingGateway.changeAvailabilityStatus(event));
    }
}
