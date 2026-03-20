package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.Incident;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    Optional<Incident> findByReferenceCode(String referenceCode);
}