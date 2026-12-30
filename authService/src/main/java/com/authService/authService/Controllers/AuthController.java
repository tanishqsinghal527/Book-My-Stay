package com.authService.authService.Controllers;

import com.authService.authService.DTOS.*;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Exceptions.AccessDeniedException;
import com.authService.authService.Service.IRegisterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class AuthController {

    private final IRegisterService registerService;

    @Value("${internal.service.key:local-dev-internal-key}")
    private String internalServiceKey;

    @PostMapping("/register")
    public ResponseEntity<RegisterUserResDTO> registerUser(@RequestBody RegisterUserReqDTO dto){
        RegisterUserResDTO res =registerService.registerUser(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(res);
    }

    @PostMapping("/login")
    public LoginResDTO login(@RequestBody LoginReqDTO dto){
        return registerService.login(dto);
    }

    @PatchMapping("/roles/remove")
    public String removeRole(@RequestParam String email,@RequestParam UserRolesEnums role){
        return registerService.removeRole(email,role);
    }

    @PatchMapping("/roles/assign")
    public String assignRoleToUser(@RequestParam String email,@RequestParam UserRolesEnums role){
        return registerService.assignRoleToUser(email,role);
    }

    @PatchMapping("/becomeHost")
    public String becomeHost(){
        return  registerService.becomeHost();
    }

    @GetMapping("/profile")
    public GetUserProfileResDTO getUserProfile(){
        return registerService.getUserProfile();
    }

    @GetMapping("/internal/users/{userId}")
    public InternalUserSummaryDTO getInternalUserSummary(
            @RequestHeader(value = "x-internal-service-key", required = false) String serviceKey,
            @PathVariable UUID userId) {
        if (serviceKey == null || !internalServiceKey.equals(serviceKey)) {
            throw new AccessDeniedException("Unauthorized internal service call");
        }
        String displayName = registerService.getUserDisplayNameById(userId);
        return InternalUserSummaryDTO.builder()
                .userId(userId)
                .displayName(displayName)
                .build();
    }
}
