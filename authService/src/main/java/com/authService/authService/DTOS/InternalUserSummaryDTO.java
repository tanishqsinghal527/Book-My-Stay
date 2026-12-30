package com.authService.authService.DTOS;

import lombok.*;

import java.util.UUID;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InternalUserSummaryDTO {
    private UUID userId;
    private String displayName;
}
