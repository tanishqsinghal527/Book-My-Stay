package com.authService.authService.DTOS;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class LoginReqDTO {

    private String email;

    private String password;
}
