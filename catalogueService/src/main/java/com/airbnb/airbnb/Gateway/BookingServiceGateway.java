package com.airbnb.airbnb.Gateway;

import com.airbnb.airbnb.DTO.KafkaEvent.BookingServiceKafkaEvent;
import com.airbnb.airbnb.Exceptions.Exception.DownstreamServiceException;
import com.airbnb.airbnb.Exceptions.Exception.NonRetryableEventException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import okhttp3.OkHttpClient;
import okhttp3.ResponseBody;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import retrofit2.Call;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.jackson.JacksonConverterFactory;

@Service
@Slf4j
public class BookingServiceGateway implements IBookingServiceGateway {

    private final IBookingGateway bookingGateway;

    public BookingServiceGateway(@Value("${booking.service.url:http://localhost:8082}") String bookingServiceUrl) {
        OkHttpClient.Builder httpClient = new OkHttpClient.Builder();
        ObjectMapper mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        String baseUrl = bookingServiceUrl.endsWith("/") ? bookingServiceUrl : bookingServiceUrl + "/";
        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .addConverterFactory(JacksonConverterFactory.create(mapper))
                .client(httpClient.build())
                .build();
        this.bookingGateway = retrofit.create(IBookingGateway.class);
    }

    private String executeCall(Call<ResponseBody> call, String operation) {
        try {
            Response<ResponseBody> response = call.execute();
            if (response.isSuccessful()) {
                return response.body() != null ? response.body().string() : "";
            }
            String errorBody = response.errorBody() != null ? response.errorBody().string() : "";
            int status = response.code();
            log.error("BookingService {} failed with HTTP {}: {}", operation, status, errorBody);
            if (status == 409) {
                throw new com.airbnb.airbnb.Exceptions.Exception.ConflictException(
                        "BookingService conflict during " + operation + ": " + errorBody);
            }
            if (status == 404) {
                throw new com.airbnb.airbnb.Exceptions.Exception.NotFoundException(
                        "BookingService resource missing during " + operation + ": " + errorBody);
            }
            if (status >= 400 && status < 500 && status != 408 && status != 429) {
                throw new NonRetryableEventException("BookingService rejected " + operation + " (HTTP " + status + "): " + errorBody);
            }
            throw new DownstreamServiceException("BookingService failed during " + operation + " (HTTP " + status + ")");
        } catch (com.airbnb.airbnb.Exceptions.Exception.ConflictException | NonRetryableEventException | DownstreamServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error calling BookingService for {}", operation, e);
            throw new DownstreamServiceException("Error calling BookingService for " + operation, e);
        }
    }

    @Override
    public String addRoomsForAvailability(BookingServiceKafkaEvent event) {
        return executeCall(bookingGateway.addRoomsForAvailability(event), "addRoomsForAvailability");
    }

    @Override
    public String deleteRoomFromAvailability(BookingServiceKafkaEvent event) {
        return executeCall(bookingGateway.deleteRoomFromAvailability(event), "deleteRoomFromAvailability");
    }

    @Override
    public String changeAvailabilityStatus(BookingServiceKafkaEvent event) {
        return executeCall(bookingGateway.changeAvailabilityStatus(event), "changeAvailabilityStatus");
    }
}
