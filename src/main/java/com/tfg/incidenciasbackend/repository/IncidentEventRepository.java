package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.IncidentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentEventRepository extends JpaRepository<IncidentEvent, Long> {
    List<IncidentEvent> findByIncidentId(Long incidentId);
    List<IncidentEvent> findByIncidentIdOrderByCreatedAtDesc(Long incidentId);
}
