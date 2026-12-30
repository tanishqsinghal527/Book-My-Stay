package com.authService.authService.Service;

import com.authService.authService.DTOS.*;
import com.authService.authService.Enums.UserRolesEnums;

public interface IRegisterService {


    public RegisterUserResDTO registerUser(RegisterUserReqDTO dto);

    public LoginResDTO login(LoginReqDTO dto);

    public String removeRole(String email, UserRolesEnums role);

    // call by admin
    public String assignRoleToUser(String email, UserRolesEnums role);

    // call by guest
    public String becomeHost();


    public GetUserProfileResDTO getUserProfile();

    public String getUserDisplayNameById(java.util.UUID userId);

    }
