package edu.tecmm.ksllg.crudspringboot.config;

import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import edu.tecmm.ksllg.crudspringboot.model.User;
import edu.tecmm.ksllg.crudspringboot.repository.UserRepository;
import lombok.RequiredArgsConstructor;

/**
 * Convierte un JWT ya validado (firma, emisor, expiración) en la autenticación de la petición.
 *
 * La base de datos es la fuente de verdad: en cada petición se vuelve a cargar el usuario y
 * se toman SUS roles actuales, no los que venían en el token. Así, si un administrador
 * deshabilita, elimina o quita un rol a alguien, el cambio aplica de inmediato aunque el
 * token anterior todavía no haya expirado.
 */
@Component
@RequiredArgsConstructor
public class DatabaseJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    public static final String USER_ID_CLAIM = "uid";

    private final UserRepository userRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        // Se compara también el id, por si el usuario se eliminó y se registró otro con el mismo nombre.
        User user = userRepository.findByUsername(jwt.getSubject())
                .filter(found -> sameUserId(found, jwt))
                .orElseThrow(() -> new BadCredentialsException("El usuario del token ya no existe"));

        if (!user.isEnabled()) {
            throw new DisabledException("El usuario está deshabilitado");
        }

        List<GrantedAuthority> authorities = user.getRoles().stream()
                .map(role -> (GrantedAuthority) new SimpleGrantedAuthority(role.getName().name()))
                .toList();
        return new JwtAuthenticationToken(jwt, authorities, user.getUsername());
    }

    private static boolean sameUserId(User user, Jwt jwt) {
        Object uid = jwt.getClaims().get(USER_ID_CLAIM);
        return uid instanceof Number number && number.longValue() == user.getId();
    }
}
