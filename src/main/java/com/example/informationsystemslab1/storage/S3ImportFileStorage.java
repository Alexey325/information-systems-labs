package com.example.informationsystemslab1.storage;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.InputStream;

public class S3ImportFileStorage {

    private final S3Client s3Client;
    private final String bucket;

    public S3ImportFileStorage(S3Client s3Client, String bucket) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    public void save(String objectKey, byte[] contents) {
        var request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .contentType(MediaType.APPLICATION_JSON_VALUE)
                .build();

        try {
            s3Client.putObject(request, RequestBody.fromBytes(contents));
        } catch (SdkException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not save import file to object storage", ex);
        }
    }

    public InputStream get(String objectKey) {
        var request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();

        try {
            return s3Client.getObject(request);
        } catch (NoSuchKeyException ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Import file not found", ex);
        } catch (SdkException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not read import file from object storage", ex);
        }
    }

    public void delete(String objectKey) {
        var request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(objectKey)
                .build();

        try {
            s3Client.deleteObject(request);
        } catch (SdkException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not delete import file from object storage", ex);
        }
    }
}
