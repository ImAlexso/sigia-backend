package com.tfg.incidenciasbackend.repository;

import com.tfg.incidenciasbackend.common.enums.NotificationType;
import com.tfg.incidenciasbackend.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @EntityGraph(attributePaths = {"incident"})
    Page<Notification> findByUserIdAndDeletedFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"incident"})
    Page<Notification> findByUserIdAndDeletedFalseAndReadFalseOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @EntityGraph(attributePaths = {"incident"})
    Page<Notification> findByUserIdAndDeletedFalseAndTypeOrderByCreatedAtDesc(
            Long userId,
            NotificationType type,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"incident"})
    Page<Notification> findByUserIdAndDeletedFalseAndReadFalseAndTypeOrderByCreatedAtDesc(
            Long userId,
            NotificationType type,
            Pageable pageable
    );

    long countByUserIdAndDeletedFalseAndReadFalse(Long userId);

    Optional<Notification> findByIdAndUserIdAndDeletedFalse(Long id, Long userId);

    List<Notification> findByUserIdAndDeletedFalseAndReadFalse(Long userId);
}