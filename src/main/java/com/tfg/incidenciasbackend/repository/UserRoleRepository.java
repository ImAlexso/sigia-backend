package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {
}