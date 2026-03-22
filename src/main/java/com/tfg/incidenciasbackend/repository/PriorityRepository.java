package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.Priority;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PriorityRepository extends JpaRepository<Priority, Long> {
    Optional<Priority> findByName(String name);
    Optional<Priority> findByLevel(Integer level);
}
