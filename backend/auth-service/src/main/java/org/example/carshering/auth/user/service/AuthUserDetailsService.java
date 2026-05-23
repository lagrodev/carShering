package org.example.carshering.auth.user.service;

import lombok.RequiredArgsConstructor;
import org.example.carshering.common.security.UserPrincipal;
import org.example.carshering.auth.user.entity.AuthUser;
import org.example.carshering.auth.user.repository.AuthUserRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthUserDetailsService implements UserDetailsService {

    private final AuthUserRepository authUserRepository;

    @Transactional(readOnly = true)
    public UserPrincipal loadUserById(Long id) {
        AuthUser user = authUserRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("User not found by id: " + id));
        return toUserPrincipal(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserPrincipal loadUserByUsername(String username) throws UsernameNotFoundException {
        AuthUser user = authUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

        return toUserPrincipal(user);
    }

    private UserPrincipal toUserPrincipal(AuthUser user) {
        String roleName = user.getRole() != null ? user.getRole().getName() : "USER";
        var authority = new SimpleGrantedAuthority("ROLE_" + roleName);
        return new UserPrincipal(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getEmail(),
                List.of(authority),
                user.isBanned(),
                user.isDeleted(),
                user.isEmailVerified()
        );
    }
}
