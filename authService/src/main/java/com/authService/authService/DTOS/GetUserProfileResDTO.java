package com.authService.authService.DTOS;

import com.authService.authService.Enums.UserRolesEnums;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GetUserProfileResDTO {
    private String firstName;

    private String lastName;

    private String email;

    private List<UserRolesEnums> roles;

}
