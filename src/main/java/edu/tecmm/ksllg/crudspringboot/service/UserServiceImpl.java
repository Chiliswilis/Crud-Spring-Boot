package edu.tecmm.ksllg.crudspringboot.service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import edu.tecmm.ksllg.crudspringboot.dto.RegisterRequest;
import edu.tecmm.ksllg.crudspringboot.dto.UserResponse;
import edu.tecmm.ksllg.crudspringboot.exception.BusinessRuleException;
import edu.tecmm.ksllg.crudspringboot.exception.DuplicateResourceException;
import edu.tecmm.ksllg.crudspringboot.exception.ResourceNotFoundException;
import edu.tecmm.ksllg.crudspringboot.model.Role;
import edu.tecmm.ksllg.crudspringboot.model.RoleName;
import edu.tecmm.ksllg.crudspringboot.model.User;
import edu.tecmm.ksllg.crudspringboot.repository.RoleRepository;
import edu.tecmm.ksllg.crudspringboot.repository.UserRepository;
import edu.tecmm.ksllg.crudspringboot.util.TextNormalizer;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserResponse registerUser(RegisterRequest request) {
        String username = TextNormalizer.normalize(request.username());
        String email = TextNormalizer.normalize(request.email());

        if (userRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("El usuario '" + username + "' ya está registrado");
        }
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateResourceException("El email '" + email + "' ya está registrado");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setEnabled(true);
        user.getRoles().add(findRole(RoleName.ROLE_USER));
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return UserResponse.from(findUser(id));
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserByUsername(String username) {
        return userRepository.findByUsername(TextNormalizer.normalize(username))
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario '" + username + "' no encontrado"));
    }

    @Override
    @Transactional
    public UserResponse updateRoles(Long id, Set<RoleName> roles, String currentUsername) {
        User user = findUser(id);
        if (isSelf(user, currentUsername) && !roles.contains(RoleName.ROLE_ADMIN)) {
            throw new BusinessRuleException("No puedes quitarte a ti mismo el rol ROLE_ADMIN");
        }

        Set<Role> newRoles = new HashSet<>();
        for (RoleName roleName : roles) {
            newRoles.add(findRole(roleName));
        }
        user.getRoles().clear();
        user.getRoles().addAll(newRoles);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public UserResponse updateStatus(Long id, boolean enabled, String currentUsername) {
        User user = findUser(id);
        if (isSelf(user, currentUsername) && !enabled) {
            throw new BusinessRuleException("No puedes deshabilitar tu propia cuenta");
        }
        user.setEnabled(enabled);
        return UserResponse.from(userRepository.save(user));
    }

    @Override
    @Transactional
    public void deleteUser(Long id, String currentUsername) {
        User user = findUser(id);
        if (isSelf(user, currentUsername)) {
            throw new BusinessRuleException("No puedes eliminar tu propia cuenta");
        }
        userRepository.delete(user);
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Usuario", id));
    }

    private Role findRole(RoleName roleName) {
        // Los roles se crean al arrancar (DataInitializer); si falta alguno es un error de configuración.
        return roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("El rol " + roleName + " no existe en la base de datos"));
    }

    private static boolean isSelf(User user, String currentUsername) {
        return user.getUsername().equals(TextNormalizer.normalize(currentUsername));
    }
}
