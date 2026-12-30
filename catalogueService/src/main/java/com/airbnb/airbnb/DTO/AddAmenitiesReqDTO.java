package com.airbnb.airbnb.DTO;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AddAmenitiesReqDTO {

    @NotNull
    @Size(min = 3)
    private List<@NotNull(message = "amenityId cannot be null") UUID> amenityIds;
}
