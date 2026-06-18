package com.authService.authService.Service;

import com.authService.authService.Entity.UserEntity;
import com.authService.authService.Enums.UserRolesEnums;
import com.authService.authService.Exceptions.NotFoundException;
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

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService implements UserDetailsService {

    private final UserRepo userRepo;

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserEntity user=userRepo.findByEmail(email)
                .orElseThrow(()->new NotFoundException("user with email: "+email+" not found"));
        List<GrantedAuthority> roles=getRoleList(user.getRoles());
        log.info("user Details {}",roles);
        return User.builder()
                .username(email)
                .password(user.getPassword())
                .authorities(roles)
                .build();
    }

    public List<GrantedAuthority> getRoleList(List<UserRolesEnums> roles){
        List<GrantedAuthority> grantedAuthorities=new ArrayList<>();
        for(UserRolesEnums role: roles){
            GrantedAuthority grantedAuthority=new SimpleGrantedAuthority("ROLE_"+role.toString());
            grantedAuthorities.add(grantedAuthority);
        }
        return grantedAuthorities;
    }

}
