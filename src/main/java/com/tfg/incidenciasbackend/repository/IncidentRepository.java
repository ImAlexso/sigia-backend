package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.entity.Incident;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface IncidentRepository extends JpaRepository<Incident, Long> {

    Optional<Incident> findByReferenceCode(String referenceCode);

    Page<Incident> findByStatusName(String statusName, Pageable pageable);

    Page<Incident> findByPriorityName(String priorityName, Pageable pageable);

    Page<Incident> findByStatusNameAndPriorityName(String statusName, String priorityName, Pageable pageable);

    @Query("""
        SELECT i
        FROM Incident i
        WHERE i.createdBy.id = :userId
          AND (:status IS NULL OR i.status.name = :status)
          AND (:priority IS NULL OR i.priority.name = :priority)
    """)
    Page<Incident> findVisibleForUser(
            @Param("userId") Long userId,
            @Param("status") String status,
            @Param("priority") String priority,
            Pageable pageable
    );

    @Query("""
        SELECT i
        FROM Incident i
        WHERE i.currentTeam.id = :teamId
          AND (:status IS NULL OR i.status.name = :status)
          AND (:priority IS NULL OR i.priority.name = :priority)
    """)
    Page<Incident> findVisibleForManager(
            @Param("teamId") Long teamId,
            @Param("status") String status,
            @Param("priority") String priority,
            Pageable pageable
    );

    @Query("""
        SELECT i
        FROM Incident i
        WHERE (
                i.assignedTechnician.id = :technicianId
                OR
                (i.currentTeam.id = :teamId AND i.assignedTechnician IS NULL)
              )
          AND (:status IS NULL OR i.status.name = :status)
          AND (:priority IS NULL OR i.priority.name = :priority)
    """)
    Page<Incident> findVisibleForTechnician(
            @Param("technicianId") Long technicianId,
            @Param("teamId") Long teamId,
            @Param("status") String status,
            @Param("priority") String priority,
            Pageable pageable
    );
    @Query("""
    SELECT i
    FROM Incident i
    WHERE i.assignedTechnician.id = :technicianId
      AND (:status IS NULL OR i.status.name = :status)
      AND (:priority IS NULL OR i.priority.name = :priority)
""")
    Page<Incident> findAssignedToTechnician(
            @Param("technicianId") Long technicianId,
            @Param("status") String status,
            @Param("priority") String priority,
            Pageable pageable
    );

    @Query("""
    SELECT i
    FROM Incident i
    WHERE i.currentTeam.id = :teamId
      AND i.assignedTechnician IS NULL
      AND (:status IS NULL OR i.status.name = :status)
      AND (:priority IS NULL OR i.priority.name = :priority)
""")
    Page<Incident> findUnassignedInTeam(
            @Param("teamId") Long teamId,
            @Param("status") String status,
            @Param("priority") String priority,
            Pageable pageable
    );
}
