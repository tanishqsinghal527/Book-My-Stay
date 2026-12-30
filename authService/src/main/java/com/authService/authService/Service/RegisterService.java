package com.authService.authService.Service;

import com.authService.authService.DTOS.*;
import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Exceptions.ConflictException;
import com.authService.authService.Exceptions.InvalidException;
import com.authService.authService.Exceptions.NotFoundException;
import com.authService.authService.Repositories.UserRepo;
import com.authService.authService.Util.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegisterService implements IRegisterService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidException("Email is required");
        }
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @Override
    @Transactional
    public RegisterUserResDTO registerUser(RegisterUserReqDTO dto) {
        if (dto == null || dto.getFirstName() == null || dto.getFirstName().isBlank()
                || dto.getLastName() == null || dto.getLastName().isBlank()
                || dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new InvalidException("firstName, lastName, email and password are required");
        }
        String email = normalizeEmail(dto.getEmail());
        if (userRepo.findByEmail(email).isPresent()) {
            throw new ConflictException("User with this email already exists");
        }
        List<UserRolesEnums> roles = new ArrayList<>();
        roles.add(UserRolesEnums.GUEST);
        UserEntity user = UserEntity.builder()
                .firstName(dto.getFirstName().trim())
                .lastName(dto.getLastName().trim())
                .email(email)
                .password(passwordEncoder.encode(dto.getPassword()))
                .roles(roles)
                .build();
        try {
            userRepo.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            String msg = ex.getMostSpecificCause() != null
                    ? ex.getMostSpecificCause().getMessage().toLowerCase(Locale.ROOT)
                    : "";
            if (msg.contains("uk_user_email") || msg.contains("email") || msg.contains("duplicate")) {
                throw new ConflictException("User with this email already exists");
            }
            throw ex;
        }
        return RegisterUserResDTO.builder()
                .message("User registered successfully")
                .build();
    }

    @Override
    public LoginResDTO login(LoginReqDTO dto) {
        if (dto == null || dto.getPassword() == null || dto.getPassword().isBlank()) {
            throw new InvalidException("Email and password are required");
        }
        String email = normalizeEmail(dto.getEmail());
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, dto.getPassword()));
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User with email: " + email + " not found"));
        String token = jwtUtil.generateToken(user);
        return LoginResDTO.builder()
                .email(email)
                .token(token)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public GetUserProfileResDTO getUserProfile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetails userDetails)) {
            throw new NotFoundException("Unable to fetch user details from security context");
        }
        String email = normalizeEmail(userDetails.getUsername());
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User with email: " + email + " not found"));
        return GetUserProfileResDTO.builder()
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .roles(user.getRoles())
                .build();
    }

    @Override
    @Transactional
    public String becomeHost() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserDetails userDetails)) {
            throw new NotFoundException("Unable to fetch user details from security context");
        }
        String email = normalizeEmail(userDetails.getUsername());
        return assignRoleToUser(email, UserRolesEnums.HOST);
    }

    @Override
    @Transactional
    public String assignRoleToUser(String email, UserRolesEnums role) {
        if (role == null) {
            throw new InvalidException("Role is required");
        }
        String normalisedEmail = normalizeEmail(email);
        UserEntity user = userRepo.findByEmailForUpdate(normalisedEmail)
                .orElseThrow(() -> new NotFoundException("User with email: " + normalisedEmail + " not found"));
        if (user.getRoles().contains(role)) {
            throw new InvalidException("User with email: " + normalisedEmail + " is already a " + role);
        }
        user.getRoles().add(role);
        userRepo.save(user);
        return "Role Changed Successfully";
    }

    @Override
    @Transactional
    public String removeRole(String email, UserRolesEnums role) {
        if (role == null) {
            throw new InvalidException("Role is required");
        }
        String normalisedEmail = normalizeEmail(email);
        UserEntity user = userRepo.findByEmailForUpdate(normalisedEmail)
                .orElseThrow(() -> new NotFoundException("User with email: " + normalisedEmail + " not found"));
        if (user.getRoles().size() <= 1 && user.getRoles().contains(role)) {
            throw new InvalidException("Cannot remove the user's last remaining role");
        }
        boolean roleExisted = user.getRoles().remove(role);
        if (!roleExisted) {
            throw new InvalidException("User with email: " + normalisedEmail + " does not have role: " + role);
        }
        userRepo.save(user);
        return "Role removed successfully";
    }

    @Transactional(readOnly = true)
    public String getUserDisplayNameById(UUID userId) {
        UserEntity user = userRepo.findById(userId)
                .orElseThrow(() -> new NotFoundException("User with id: " + userId + " not found"));
        return (user.getFirstName() + " " + user.getLastName()).trim();
    }
}
