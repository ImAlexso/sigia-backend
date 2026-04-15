package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRoleRepository extends JpaRepository<UserRole, Long> {

    @Query("""
        select r.name
        from UserRole ur
        join ur.role r
        where ur.user.id = :userId
    """)
    List<String> findRoleNamesByUserId(@Param("userId") Long userId);
}