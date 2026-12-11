package edu.tecmm.ksllg.crudspringboot.service;

import java.time.Instant;
import java.util.List;

import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import edu.tecmm.ksllg.crudspringboot.config.DatabaseJwtAuthenticationConverter;
import edu.tecmm.ksllg.crudspringboot.config.JwtProperties;
import edu.tecmm.ksllg.crudspringboot.config.SecurityConfig;
import edu.tecmm.ksllg.crudspringboot.model.User;
import lombok.RequiredArgsConstructor;

/** Genera los JWT firmados con HS256. */
@Service
@RequiredArgsConstructor
public class TokenService {

    private final JwtEncoder jwtEncoder;
    private final JwtProperties jwtProperties;

    public String generateToken(User user) {
        Instant now = Instant.now();
        List<String> roles = user.getRoles().stream()
                .map(role -> role.getName().name())
                .sorted()
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(jwtProperties.issuer())
                .issuedAt(now)
                .expiresAt(now.plus(jwtProperties.expiration()))
                .subject(user.getUsername())
                .claim(DatabaseJwtAuthenticationConverter.USER_ID_CLAIM, user.getId())
                .claim(SecurityConfig.ROLES_CLAIM, roles)
                .build();

        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long expirationSeconds() {
        return jwtProperties.expiration().toSeconds();
    }
}
