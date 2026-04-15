package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.IncidentMessage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentMessageRepository extends JpaRepository<IncidentMessage, Long> {
    List<IncidentMessage> findByIncidentId(Long incidentId);
}