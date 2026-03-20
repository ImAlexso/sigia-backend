package com.tfg.incidenciasbackend.service.impl;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.tfg.incidenciasbackend.service.BlobStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Service
@RequiredArgsConstructor
public class AzureBlobStorageServiceImpl implements BlobStorageService {

    private final BlobContainerClient blobContainerClient;

    @Override
    public String uploadFile(MultipartFile file, String blobName) {
        try {
            BlobClient blobClient = blobContainerClient.getBlobClient(blobName);
            blobClient.upload(file.getInputStream(), file.getSize(), true);
            return blobName;
        } catch (IOException e) {
            throw new RuntimeException("Error uploading file to Azure Blob Storage", e);
        }
    }
}
