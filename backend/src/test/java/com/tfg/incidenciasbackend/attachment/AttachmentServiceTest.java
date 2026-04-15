package com.tfg.incidenciasbackend.attachment;

import com.tfg.incidenciasbackend.common.enums.AttachmentType;
import com.tfg.incidenciasbackend.dto.attachment.AttachmentResponse;
import com.tfg.incidenciasbackend.entity.Attachment;
import com.tfg.incidenciasbackend.entity.Incident;
import com.tfg.incidenciasbackend.entity.IncidentStatus;
import com.tfg.incidenciasbackend.entity.Team;
import com.tfg.incidenciasbackend.entity.User;
import com.tfg.incidenciasbackend.exception.BadRequestException;
import com.tfg.incidenciasbackend.exception.ResourceNotFoundException;
import com.tfg.incidenciasbackend.repository.AttachmentRepository;
import com.tfg.incidenciasbackend.repository.IncidentEventRepository;
import com.tfg.incidenciasbackend.repository.IncidentRepository;
import com.tfg.incidenciasbackend.service.AuthorizationService;
import com.tfg.incidenciasbackend.service.BlobStorageService;
import com.tfg.incidenciasbackend.service.CurrentUserService;
import com.tfg.incidenciasbackend.service.NotificationService;
import com.tfg.incidenciasbackend.service.azure.AzureBlobService;
import com.tfg.incidenciasbackend.service.impl.AttachmentServiceImpl;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

@ExtendWith(MockitoExtension.class)
class AttachmentServiceTest {

    @Mock
    private AuthorizationService authorizationService;

    @Mock
    private CurrentUserService currentUserService;

    @Mock
    private AzureBlobService azureBlobService;

    @Mock
    private IncidentEventRepository incidentEventRepository;

    @Mock
    private AttachmentRepository attachmentRepository;

    @Mock
    private IncidentRepository incidentRepository;

    @Mock
    private BlobStorageService blobStorageService;

    @Mock
    private MultipartFile file;

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private AttachmentServiceImpl attachmentService;

    @Test
    void shouldUploadPublicAttachmentSuccessfully() {
        Long incidentId = 1L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(10L, "tech@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(file.getOriginalFilename()).thenReturn("evidencia.txt");
        when(file.getContentType()).thenReturn("text/plain");
        when(file.getSize()).thenReturn(123L);
        when(blobStorageService.uploadFile(any(MultipartFile.class), startsWith("incidents/" + incidentId + "/")))
                .thenReturn("incidents/" + incidentId + "/evidencia.txt");

        when(attachmentRepository.save(any(Attachment.class))).thenAnswer(inv -> {
            Attachment att = inv.getArgument(0);
            att.setId(100L);
            att.setCreatedAt(LocalDateTime.now());
            return att;
        });

        AttachmentResponse response = attachmentService.uploadAttachment(
                incidentId,
                file,
                AttachmentType.USER_EVIDENCE
        );

        Assertions.assertEquals(100L, response.getId());
        Assertions.assertEquals(incidentId, response.getIncidentId());
        Assertions.assertEquals("evidencia.txt", response.getOriginalFileName());
        Assertions.assertEquals("text/plain", response.getContentType());
        Assertions.assertEquals(123L, response.getFileSize());
        Assertions.assertEquals("tech@incidencias.com", response.getUploadedByEmail());
        Assertions.assertEquals("USER_EVIDENCE", response.getAttachmentType());
        Assertions.assertNotNull(response.getCreatedAt());

        verify(blobStorageService).uploadFile(any(MultipartFile.class), startsWith("incidents/" + incidentId + "/"));
        verify(attachmentRepository).save(any(Attachment.class));
        verify(incidentEventRepository).save(any());
        verify(notificationService).notifyAttachmentUploaded(eq(incident), any(Attachment.class));
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileUploadingAttachment() {
        Long incidentId = 999L;

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> attachmentService.uploadAttachment(incidentId, file, AttachmentType.USER_EVIDENCE)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenUploadingAttachmentToClosedIncident() {
        Long incidentId = 2L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(11L, "tech2@incidencias.com", team);
        Incident incident = createIncident(incidentId, "CLOSED", team);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> attachmentService.uploadAttachment(incidentId, file, AttachmentType.USER_EVIDENCE)
        );

        Assertions.assertEquals("Cannot upload attachments to a closed incident", exception.getMessage());
        verify(blobStorageService, never()).uploadFile(any(), any());
    }

    @Test
    void shouldThrowWhenUserHasNoAccessWhileUploadingAttachment() {
        Long incidentId = 3L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(12L, "noaccess@incidencias.com", null);
        Incident incident = createIncident(incidentId, "OPEN", team);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        doThrow(new AccessDeniedException("You do not have access to this incident"))
                .when(authorizationService)
                .validateIncidentAccess(currentUser, incident);

        AccessDeniedException exception = Assertions.assertThrows(
                AccessDeniedException.class,
                () -> attachmentService.uploadAttachment(incidentId, file, AttachmentType.USER_EVIDENCE)
        );

        Assertions.assertEquals("You do not have access to this incident", exception.getMessage());
        verify(blobStorageService, never()).uploadFile(any(), any());
    }

    @Test
    void shouldThrowWhenEndUserUploadsTechnicianEvidence() {
        Long incidentId = 4L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(13L, "user@incidencias.com", null);
        Incident incident = createIncident(incidentId, "OPEN", team);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(authorizationService.isTechnician(currentUser)).thenReturn(false);
        when(authorizationService.isManager(currentUser)).thenReturn(false);
        when(authorizationService.isAdmin(currentUser)).thenReturn(false);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> attachmentService.uploadAttachment(incidentId, file, AttachmentType.TECHNICIAN_EVIDENCE)
        );

        Assertions.assertEquals(
                "Only technicians, managers or admins can upload technician evidence",
                exception.getMessage()
        );
    }

    @Test
    void shouldThrowWhenTechnicianUploadsManagerEvidence() {
        Long incidentId = 5L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(14L, "tech@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(authorizationService.isManager(currentUser)).thenReturn(false);
        when(authorizationService.isAdmin(currentUser)).thenReturn(false);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> attachmentService.uploadAttachment(incidentId, file, AttachmentType.MANAGER_EVIDENCE)
        );

        Assertions.assertEquals(
                "Only managers or admins can upload manager evidence",
                exception.getMessage()
        );
    }

    @Test
    void shouldReturnDownloadUrlSuccessfully() {
        Long incidentId = 6L;
        Long attachmentId = 60L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(15L, "manager@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        Attachment attachment = createAttachment(
                attachmentId,
                incident,
                currentUser,
                AttachmentType.USER_EVIDENCE,
                "blob-name-test",
                "doc.pdf",
                false
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(azureBlobService.generateDownloadSasUrl("blob-name-test")).thenReturn("https://fake-sas-url");

        String url = attachmentService.getDownloadUrl(incidentId, attachmentId);

        Assertions.assertEquals("https://fake-sas-url", url);
        verify(authorizationService).validateIncidentAccess(currentUser, incident);
        verify(azureBlobService).generateDownloadSasUrl("blob-name-test");
    }

    @Test
    void shouldThrowWhenAttachmentDoesNotBelongToIncidentWhileGettingDownloadUrl() {
        Long incidentId = 7L;
        Long attachmentId = 70L;

        Team team = createTeam(1L, "IT_SUPPORT");
        Incident otherIncident = createIncident(999L, "OPEN", team);
        User currentUser = createUser(16L, "tech@incidencias.com", team);

        Attachment attachment = createAttachment(
                attachmentId,
                otherIncident,
                currentUser,
                AttachmentType.USER_EVIDENCE,
                "blob-name-test",
                "doc.pdf",
                false
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> attachmentService.getDownloadUrl(incidentId, attachmentId)
        );

        Assertions.assertEquals("Attachment does not belong to the incident", exception.getMessage());
    }

    @Test
    void shouldThrowWhenAttachmentIsDeletedWhileGettingDownloadUrl() {
        Long incidentId = 8L;
        Long attachmentId = 80L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(17L, "tech@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        Attachment attachment = createAttachment(
                attachmentId,
                incident,
                currentUser,
                AttachmentType.USER_EVIDENCE,
                "blob-name-test",
                "doc.pdf",
                true
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> attachmentService.getDownloadUrl(incidentId, attachmentId)
        );

        Assertions.assertEquals("Attachment not found", exception.getMessage());
    }

    @Test
    void shouldReturnOnlyNonDeletedAttachmentsWhenGettingByIncidentId() {
        Long incidentId = 9L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User currentUser = createUser(18L, "manager@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        Attachment activeAttachment = createAttachment(
                91L,
                incident,
                currentUser,
                AttachmentType.USER_EVIDENCE,
                "blob-1",
                "active.txt",
                false
        );

        Attachment deletedAttachment = createAttachment(
                92L,
                incident,
                currentUser,
                AttachmentType.USER_EVIDENCE,
                "blob-2",
                "deleted.txt",
                true
        );

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.of(incident));
        when(currentUserService.getCurrentUser()).thenReturn(currentUser);
        when(attachmentRepository.findByIncidentId(incidentId)).thenReturn(List.of(activeAttachment, deletedAttachment));

        List<AttachmentResponse> responses = attachmentService.getAttachmentsByIncidentId(incidentId);

        Assertions.assertEquals(1, responses.size());
        Assertions.assertEquals("active.txt", responses.get(0).getOriginalFileName());
        Assertions.assertNotNull(responses.get(0).getCreatedAt());
    }

    @Test
    void shouldThrowWhenIncidentNotFoundWhileGettingAttachments() {
        Long incidentId = 1000L;

        when(incidentRepository.findById(incidentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> attachmentService.getAttachmentsByIncidentId(incidentId)
        );

        Assertions.assertEquals("Incident not found", exception.getMessage());
    }

    @Test
    void shouldSoftDeleteAttachmentSuccessfully() {
        Long incidentId = 10L;
        Long attachmentId = 100L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User manager = createUser(19L, "manager@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        Attachment attachment = createAttachment(
                attachmentId,
                incident,
                manager,
                AttachmentType.USER_EVIDENCE,
                "blob-delete",
                "delete-me.txt",
                false
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(authorizationService.isManager(manager)).thenReturn(true);

        attachmentService.deleteAttachment(incidentId, attachmentId);

        Assertions.assertTrue(attachment.getIsDeleted());
        Assertions.assertNotNull(attachment.getDeletedAt());
        Assertions.assertEquals(manager, attachment.getDeletedBy());

        verify(attachmentRepository).save(attachment);
        verify(incidentEventRepository).save(any());
    }

    @Test
    void shouldThrowWhenAttachmentNotFoundWhileDeleting() {
        Long incidentId = 11L;
        Long attachmentId = 110L;

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.empty());

        ResourceNotFoundException exception = Assertions.assertThrows(
                ResourceNotFoundException.class,
                () -> attachmentService.deleteAttachment(incidentId, attachmentId)
        );

        Assertions.assertEquals("Attachment not found", exception.getMessage());
    }

    @Test
    void shouldThrowWhenAttachmentDoesNotBelongToIncidentWhileDeleting() {
        Long incidentId = 12L;
        Long attachmentId = 120L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User manager = createUser(20L, "manager@incidencias.com", team);
        Incident otherIncident = createIncident(999L, "OPEN", team);

        Attachment attachment = createAttachment(
                attachmentId,
                otherIncident,
                manager,
                AttachmentType.USER_EVIDENCE,
                "blob-delete",
                "delete-me.txt",
                false
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> attachmentService.deleteAttachment(incidentId, attachmentId)
        );

        Assertions.assertEquals("Attachment does not belong to the incident", exception.getMessage());
    }

    @Test
    void shouldThrowWhenDeletingAttachmentFromClosedIncident() {
        Long incidentId = 13L;
        Long attachmentId = 130L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User manager = createUser(21L, "manager@incidencias.com", team);
        Incident incident = createIncident(incidentId, "CLOSED", team);

        Attachment attachment = createAttachment(
                attachmentId,
                incident,
                manager,
                AttachmentType.USER_EVIDENCE,
                "blob-delete",
                "delete-me.txt",
                false
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        when(currentUserService.getCurrentUser()).thenReturn(manager);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> attachmentService.deleteAttachment(incidentId, attachmentId)
        );

        Assertions.assertEquals("Cannot delete attachments from a closed incident", exception.getMessage());
    }

    @Test
    void shouldThrowWhenNonManagerOrAdminDeletesAttachment() {
        Long incidentId = 14L;
        Long attachmentId = 140L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User technician = createUser(22L, "tech@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        Attachment attachment = createAttachment(
                attachmentId,
                incident,
                technician,
                AttachmentType.USER_EVIDENCE,
                "blob-delete",
                "delete-me.txt",
                false
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        when(currentUserService.getCurrentUser()).thenReturn(technician);
        when(authorizationService.isManager(technician)).thenReturn(false);
        when(authorizationService.isAdmin(technician)).thenReturn(false);

        AccessDeniedException exception = Assertions.assertThrows(
                AccessDeniedException.class,
                () -> attachmentService.deleteAttachment(incidentId, attachmentId)
        );

        Assertions.assertEquals("You are not allowed to delete attachments", exception.getMessage());
    }

    @Test
    void shouldThrowWhenAttachmentAlreadyDeleted() {
        Long incidentId = 15L;
        Long attachmentId = 150L;

        Team team = createTeam(1L, "IT_SUPPORT");
        User manager = createUser(23L, "manager@incidencias.com", team);
        Incident incident = createIncident(incidentId, "OPEN", team);

        Attachment attachment = createAttachment(
                attachmentId,
                incident,
                manager,
                AttachmentType.USER_EVIDENCE,
                "blob-delete",
                "delete-me.txt",
                true
        );

        when(attachmentRepository.findById(attachmentId)).thenReturn(Optional.of(attachment));
        when(currentUserService.getCurrentUser()).thenReturn(manager);
        when(authorizationService.isManager(manager)).thenReturn(true);

        BadRequestException exception = Assertions.assertThrows(
                BadRequestException.class,
                () -> attachmentService.deleteAttachment(incidentId, attachmentId)
        );

        Assertions.assertEquals("Attachment already deleted", exception.getMessage());
    }

    private Incident createIncident(Long id, String statusName, Team team) {
        Incident incident = new Incident();
        incident.setId(id);
        incident.setCurrentTeam(team);

        IncidentStatus status = new IncidentStatus();
        status.setName(statusName);
        incident.setStatus(status);

        return incident;
    }

    private Attachment createAttachment(
            Long id,
            Incident incident,
            User uploadedBy,
            AttachmentType attachmentType,
            String blobName,
            String originalFileName,
            boolean isDeleted
    ) {
        Attachment attachment = new Attachment();
        attachment.setId(id);
        attachment.setIncident(incident);
        attachment.setUploadedBy(uploadedBy);
        attachment.setAttachmentType(attachmentType);
        attachment.setBlobName(blobName);
        attachment.setOriginalFileName(originalFileName);
        attachment.setContentType("text/plain");
        attachment.setFileSize(123L);
        attachment.setIsDeleted(isDeleted);
        attachment.setCreatedAt(LocalDateTime.now());
        return attachment;
    }

    private Team createTeam(Long id, String name) {
        Team team = new Team();
        team.setId(id);
        team.setName(name);
        return team;
    }

    private User createUser(Long id, String email, Team team) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setTeam(team);
        return user;
    }
}

/*
TRACKING TESTS

shouldUploadPublicAttachmentSuccessfully
- Comprueba el flujo feliz de subida de attachment.

shouldThrowWhenIncidentNotFoundWhileUploadingAttachment
- Comprueba que uploadAttachment falla si la incidencia no existe.

shouldThrowWhenUploadingAttachmentToClosedIncident
- Comprueba que no se pueden subir adjuntos a incidencias cerradas.

shouldThrowWhenUserHasNoAccessWhileUploadingAttachment
- Comprueba que uploadAttachment falla si el usuario no tiene acceso a la incidencia.

shouldThrowWhenEndUserUploadsTechnicianEvidence
- Comprueba que solo técnico/manager/admin pueden subir TECHNICIAN_EVIDENCE.

shouldThrowWhenTechnicianUploadsManagerEvidence
- Comprueba que solo manager/admin pueden subir MANAGER_EVIDENCE.

shouldReturnDownloadUrlSuccessfully
- Comprueba el flujo feliz de generación de URL de descarga.

shouldThrowWhenAttachmentDoesNotBelongToIncidentWhileGettingDownloadUrl
- Comprueba que falla si el attachment no pertenece a la incidencia indicada.

shouldThrowWhenAttachmentIsDeletedWhileGettingDownloadUrl
- Comprueba que no se puede descargar un attachment borrado.

shouldReturnOnlyNonDeletedAttachmentsWhenGettingByIncidentId
- Comprueba que al listar adjuntos se filtran los borrados.

shouldThrowWhenIncidentNotFoundWhileGettingAttachments
- Comprueba que getAttachmentsByIncidentId falla si la incidencia no existe.

shouldSoftDeleteAttachmentSuccessfully
- Comprueba el borrado lógico correcto de un attachment.

shouldThrowWhenAttachmentNotFoundWhileDeleting
- Comprueba que deleteAttachment falla si el attachment no existe.

shouldThrowWhenAttachmentDoesNotBelongToIncidentWhileDeleting
- Comprueba que falla si el attachment no pertenece a la incidencia indicada.

shouldThrowWhenDeletingAttachmentFromClosedIncident
- Comprueba que no se pueden borrar adjuntos de incidencias cerradas.

shouldThrowWhenNonManagerOrAdminDeletesAttachment
- Comprueba que solo manager/admin pueden borrar adjuntos.

shouldThrowWhenAttachmentAlreadyDeleted
- Comprueba que no se puede borrar dos veces un attachment ya borrado.
*/