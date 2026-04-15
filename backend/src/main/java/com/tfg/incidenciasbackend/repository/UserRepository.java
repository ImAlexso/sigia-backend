package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    @Query("""
           SELECT u
           FROM User u
           LEFT JOIN FETCH u.team
           WHERE u.id = :id
           """)
    Optional<User> findByIdWithTeam(@Param("id") Long id);

    @Query("""
       SELECT DISTINCT u
       FROM UserRole ur
       JOIN ur.user u
       JOIN ur.role r
       LEFT JOIN FETCH u.team
       WHERE r.name = 'TECHNICIAN'
         AND u.active = true
         AND u.team.id = :teamId
       ORDER BY u.firstName, u.lastName
       """)
    List<User> findActiveTechniciansByTeamId(@Param("teamId") Long teamId);

    @Query("""
       SELECT DISTINCT u
       FROM UserRole ur
       JOIN ur.user u
       JOIN ur.role r
       LEFT JOIN FETCH u.team
       WHERE r.name = 'MANAGER'
         AND u.active = true
         AND u.team.id = :teamId
       ORDER BY u.firstName, u.lastName
       """)
    List<User> findActiveManagersByTeamId(@Param("teamId") Long teamId);
}