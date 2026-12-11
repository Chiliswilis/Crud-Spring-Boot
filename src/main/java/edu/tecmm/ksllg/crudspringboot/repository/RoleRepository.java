package edu.tecmm.ksllg.crudspringboot.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import edu.tecmm.ksllg.crudspringboot.model.Role;
import edu.tecmm.ksllg.crudspringboot.model.RoleName;

@Repository
public interface RoleRepository extends JpaRepository<Role, Long> {

    Optional<Role> findByName(RoleName name);
}
