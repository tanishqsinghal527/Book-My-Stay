package com.booking.booking.DTO;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserResDTO {

    private UUID userId;

    private String userName;

    private String userEmail;

    private String userContactNumber;
}
