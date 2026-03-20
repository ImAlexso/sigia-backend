package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.Incident;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {
    Optional<Incident> findByReferenceCode(String referenceCode);

    Page<Incident> findByStatusName(String statusName, Pageable pageable);

    Page<Incident> findByPriorityName(String priorityName, Pageable pageable);

    Page<Incident> findByStatusNameAndPriorityName(String statusName, String priorityName, Pageable pageable);
}