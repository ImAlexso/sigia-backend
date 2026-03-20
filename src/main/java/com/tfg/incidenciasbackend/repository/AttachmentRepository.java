package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttachmentRepository extends JpaRepository<Attachment, Long> {
    List<Attachment> findByIncidentId(Long incidentId);
}