package com.authService.authService.Service;

import com.authService.authService.DTOS.*;
import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Exceptions.AccessDeniedException;
import com.authService.authService.Exceptions.InvalidException;
import com.authService.authService.Exceptions.NotFoundException;
import com.authService.authService.Util.JwtUtil;
import com.authService.authService.Repositories.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.parameters.P;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegisterService implements IRegisterService{

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final AuthenticationManager authenticationManager;

    @Override
    public RegisterUserResDTO registerUser(RegisterUserReqDTO dto){
        String email=dto.getEmail().trim();
        UserEntity isExist=userRepo.findByEmail(email).orElse(null);
        log.info("user exist : {}",isExist);
        if(isExist!=null){
            throw new InvalidException("User with this username already exist");
        }
        List<UserRolesEnums> roles=new ArrayList<>();
        roles.add(UserRolesEnums.GUEST);
        UserEntity user=UserEntity.builder()
                .firstName(dto.getFirstName())
                .lastName(dto.getLastName())
                .email(email)
                .password(passwordEncoder.encode(dto.getPassword()))
                .roles(roles)
                .build();
        userRepo.save(user);
        return RegisterUserResDTO.builder()
                .message("User registered successfully")
                .build();
    }
    @Override
    public LoginResDTO login(LoginReqDTO dto){
        log.info("we are in login service");
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(dto.getEmail(), dto.getPassword()));
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
        log.info("authenticated");
        String email=dto.getEmail().trim();
        UserEntity user = userRepo.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User with email: " + email + " not found"));
        String token=jwtUtil.generateToken(user);
        return LoginResDTO.builder()
                .email(email)
                .token(token)
                .build();
    }

    // fetching user profile from db as db is the only source of truth
    @Override
    public GetUserProfileResDTO getUserProfile(){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth==null){
            throw new NotFoundException("unable to fetch authentication from security context");
        }
        UserDetails userDetails = (UserDetails) auth.getPrincipal();
        if(userDetails==null){
            throw new NotFoundException("unable to fetch user details from security context");
        }
        String email = userDetails.getUsername().trim();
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
    public String becomeHost(){
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth==null){
            throw new NotFoundException("unable to fetch authentication from security context");
        }
        UserDetails userDetails = (UserDetails) auth.getPrincipal();
        if(userDetails==null){
            throw new NotFoundException("unable to fetch user details from security context");
        }
        String email = userDetails.getUsername().trim();
        return assignRoleToUser(email.trim(),UserRolesEnums.HOST);
    }

    @Override
    public String assignRoleToUser(String email, UserRolesEnums role) {
        String normalisedEmail=email.trim();
        UserEntity user = userRepo.findByEmail(normalisedEmail)
                .orElseThrow(() -> new NotFoundException("User with email: " + normalisedEmail + " not found"));
        for(UserRolesEnums userRole : user.getRoles()){
            if(userRole==role){
                throw new InvalidException("User with email: "+normalisedEmail+" is already a "+role);
            }
        }
        user.getRoles().add(role);
        userRepo.save(user);
        return "Role Changed Successfully";
    }

    @Override
    public String removeRole(String email, UserRolesEnums role) {
        String normalisedEmail=email.trim();
        UserEntity user = userRepo.findByEmail(normalisedEmail)
                .orElseThrow(() -> new NotFoundException("User with email: " + normalisedEmail + " not found"));
        boolean roleExisted =user.getRoles().remove(role);
        if(!roleExisted ){
            throw new InvalidException("User with email: "+normalisedEmail+" does not have role: "+role);
        }
        userRepo.save(user);
        return "Role removed successfully";
    }

}
