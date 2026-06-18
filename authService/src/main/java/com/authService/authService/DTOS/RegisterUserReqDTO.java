package com.authService.authService.DTOS;

import jakarta.persistence.Column;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RegisterUserReqDTO {

    private String firstName;

    private String lastName;

    private String email;

    private String password;
}
