package edu.tecmm.ksllg.crudspringboot.service;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.tecmm.ksllg.crudspringboot.dto.AuthResponse;
import edu.tecmm.ksllg.crudspringboot.dto.LoginRequest;
import edu.tecmm.ksllg.crudspringboot.dto.UserResponse;
import edu.tecmm.ksllg.crudspringboot.model.User;
import edu.tecmm.ksllg.crudspringboot.repository.UserRepository;
import edu.tecmm.ksllg.crudspringboot.util.TextNormalizer;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final TokenService tokenService;

    /**
     * Valida credenciales y devuelve el token.
     * Si fallan (usuario inexistente, contraseña errónea o cuenta deshabilitada),
     * AuthenticationManager lanza AuthenticationException y se responde 401.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(
                        TextNormalizer.normalize(request.username()), request.password()));

        // Se necesita la entidad (id y roles) para armar el token y la respuesta.
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new BadCredentialsException("Usuario o contraseña incorrectos"));
        String token = tokenService.generateToken(user);
        return AuthResponse.bearer(token, tokenService.expirationSeconds(), UserResponse.from(user));
    }
}
