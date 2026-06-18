package com.authService.authService.DTOS;


import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GetUserProfileReqDTO {

    private String email;
}
