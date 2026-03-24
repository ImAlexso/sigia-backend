package com.tfg.incidenciasbackend;

import com.azure.storage.blob.BlobContainerClient;
import com.tfg.incidenciasbackend.service.azure.AzureBlobService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class IncidenciasBackendApplicationTests {
    @MockitoBean
    private AzureBlobService azureBlobService;
    @MockitoBean
    private BlobContainerClient blobContainerClient;
    @Test
    void contextLoads() {
    }
    // NOTE:
// This test ensures that the Spring context loads correctly.
// External integrations (Azure Blob, etc.) are mocked to avoid real connections.
}
