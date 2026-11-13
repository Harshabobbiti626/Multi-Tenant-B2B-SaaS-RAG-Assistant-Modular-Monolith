package com.enterprise.saas.document.storage;

import io.minio.*;
import io.minio.errors.MinioException;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinIOService {

    private final MinIOProperties properties;
    private MinioClient minioClient;

    @PostConstruct
    public void init() {
        try {
            this.minioClient = MinioClient.builder()
                    .endpoint(properties.getEndpoint())
                    .credentials(properties.getAccessKey(), properties.getSecretKey())
                    .build();

            boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(properties.getBucketName()).build());
            if (!found) {
                minioClient.makeBucket(MakeBucketArgs.builder().bucket(properties.getBucketName()).build());
                log.info("Initialized MinIO bucket: {}", properties.getBucketName());
            }
        } catch (Exception e) {
            log.warn("MinIO initialization deferred or unavailable at startup: {}", e.getMessage());
        }
    }

    public void uploadFile(String objectKey, InputStream inputStream, long size, String contentType) {
        ensureClient();
        try {
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(objectKey)
                            .stream(inputStream, size, -1)
                            .contentType(contentType)
                            .build()
            );
            log.info("Uploaded object {} (size: {} bytes) to MinIO", objectKey, size);
        } catch (Exception e) {
            log.error("Failed to upload object {} to MinIO", objectKey, e);
            throw new RuntimeException("MinIO upload failure: " + e.getMessage(), e);
        }
    }

    public InputStream getFileInputStream(String objectKey) {
        ensureClient();
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(objectKey)
                            .build()
            );
        } catch (Exception e) {
            log.error("Failed to fetch object {} from MinIO", objectKey, e);
            throw new RuntimeException("MinIO fetch failure: " + e.getMessage(), e);
        }
    }

    public void deleteFile(String objectKey) {
        ensureClient();
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(objectKey)
                            .build()
            );
            log.info("Deleted object {} from MinIO", objectKey);
        } catch (Exception e) {
            log.error("Failed to delete object {} from MinIO", objectKey, e);
        }
    }

    private void ensureClient() {
        if (this.minioClient == null) {
            this.minioClient = MinioClient.builder()
                    .endpoint(properties.getEndpoint())
                    .credentials(properties.getAccessKey(), properties.getSecretKey())
                    .build();
        }
    }
}

