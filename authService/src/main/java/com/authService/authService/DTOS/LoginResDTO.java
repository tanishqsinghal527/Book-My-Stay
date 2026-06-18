package com.authService.authService.DTOS;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoginResDTO {

    private String email;

    private String token;
}
