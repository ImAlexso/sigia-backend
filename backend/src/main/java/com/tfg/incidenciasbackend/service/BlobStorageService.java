package com.tfg.incidenciasbackend.service;

import org.springframework.web.multipart.MultipartFile;

public interface BlobStorageService {

    String uploadFile(MultipartFile file, String blobName);
}