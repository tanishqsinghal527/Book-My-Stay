package com.booking.booking.DTO;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RedisDTO {

    private UUID bookingId;
    private UUID guestId;
}
