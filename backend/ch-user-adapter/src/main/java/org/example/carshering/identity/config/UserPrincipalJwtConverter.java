package org.example.carshering.identity.config;

import org.example.carshering.common.security.UserPrincipal;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserPrincipalJwtConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        List<String> roles = jwt.getClaimAsStringList("authorities");
        List<SimpleGrantedAuthority> authorities = roles == null
                ? List.of()
                : roles.stream().map(SimpleGrantedAuthority::new).toList();

        Object rawId = jwt.getClaim("uid");
        Long id = rawId instanceof Integer i ? i.longValue() : ((Number) rawId).longValue();

        String username = jwt.getSubject();
        String email    = jwt.getClaimAsString("email");
        Boolean banned  = jwt.getClaimAsBoolean("banned");

        var principal = new UserPrincipal(
                id, username, null, email, authorities,
                Boolean.TRUE.equals(banned), false, false
        );
        return new UsernamePasswordAuthenticationToken(principal, null, authorities);
    }
}
