package edu.tecmm.ksllg.crudspringboot.service;

import java.util.List;
import java.util.Set;

import edu.tecmm.ksllg.crudspringboot.dto.RegisterRequest;
import edu.tecmm.ksllg.crudspringboot.dto.UserResponse;
import edu.tecmm.ksllg.crudspringboot.model.RoleName;

public interface UserService {

    UserResponse registerUser(RegisterRequest request);

    List<UserResponse> getAllUsers();

    UserResponse getUserById(Long id);

    UserResponse getUserByUsername(String username);

    /** Reemplaza los roles del usuario. currentUsername = quien hace la petición. */
    UserResponse updateRoles(Long id, Set<RoleName> roles, String currentUsername);

    UserResponse updateStatus(Long id, boolean enabled, String currentUsername);

    void deleteUser(Long id, String currentUsername);
}
