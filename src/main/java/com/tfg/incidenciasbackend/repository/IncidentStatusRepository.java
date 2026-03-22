package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.IncidentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IncidentStatusRepository extends JpaRepository<IncidentStatus, Long> {
    Optional<IncidentStatus> findByName(String name);
}
