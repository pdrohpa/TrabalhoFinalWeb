package com.ifsp.users.repositories;

import com.ifsp.users.entities.Role;
import com.ifsp.users.enums.RoleName;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {
    Optional<Role> findByName(RoleName name);
}