package com.airbnb.airbnb.DTO.InterserviceCommunicationDTOS;

import com.airbnb.airbnb.Entities.PropertyEntity;
import jakarta.persistence.Column;
import jakarta.persistence.OneToOne;
import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InterserviceAddressDTO {

    private String address;

    private String landmark;

    private String state;

    private String pinCode;

    private double longitude;

    private double latitude;

    private String city;
}
