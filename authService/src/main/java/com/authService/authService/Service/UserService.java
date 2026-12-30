package com.authService.authService.Service;

import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Repositories.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService implements UserDetailsService {

    private final UserRepo userRepo;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        String normalizedEmail = email != null ? email.trim().toLowerCase(Locale.ROOT) : "";
        UserEntity user = userRepo.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User with email: " + normalizedEmail + " not found"));
        List<GrantedAuthority> roles = getRoleList(user.getRoles());
        return User.builder()
                .username(user.getEmail())
                .password(user.getPassword())
                .authorities(roles)
                .build();
    }

    public List<GrantedAuthority> getRoleList(List<UserRolesEnums> roles) {
        List<GrantedAuthority> grantedAuthorities = new ArrayList<>();
        if (roles != null) {
            for (UserRolesEnums role : roles) {
                grantedAuthorities.add(new SimpleGrantedAuthority("ROLE_" + role.name()));
            }
        }
        return grantedAuthorities;
    }
}
