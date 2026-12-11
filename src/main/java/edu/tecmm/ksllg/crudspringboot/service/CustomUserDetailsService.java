package edu.tecmm.ksllg.crudspringboot.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.tecmm.ksllg.crudspringboot.model.User;
import edu.tecmm.ksllg.crudspringboot.repository.UserRepository;
import edu.tecmm.ksllg.crudspringboot.util.TextNormalizer;
import lombok.RequiredArgsConstructor;

/** Indica a Spring Security cómo cargar un usuario (y sus roles) desde la base de datos. */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(TextNormalizer.normalize(username))
                .orElseThrow(() -> new UsernameNotFoundException("Usuario no encontrado"));

        return org.springframework.security.core.userdetails.User.withUsername(user.getUsername())
                .password(user.getPassword())
                .authorities(user.getRoles().stream().map(role -> role.getName().name()).toArray(String[]::new))
                .disabled(!user.isEnabled())
                .build();
    }
}
