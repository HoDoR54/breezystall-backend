package com.breezystall.common.infrastructure.storage;

import com.breezystall.common.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedPutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.util.Optional;

@Service
public class R2FileStorageService implements FileStorageService {

    private static final String NOT_FOUND_ERROR_CODE = "FILE_NOT_FOUND";
    private static final String STORAGE_ERROR_CODE = "FILE_STORAGE_ERROR";

    private final S3Client s3Client;
    private final S3Presigner presigner;
    private final R2Properties properties;

    public R2FileStorageService(S3Client r2Client, S3Presigner r2Presigner, R2Properties properties) {
        this.s3Client = r2Client;
        this.presigner = r2Presigner;
        this.properties = properties;
    }

    @Override
    public StoredObject upload(String key, byte[] content, String contentType) {
        return put(key, RequestBody.fromBytes(content), contentType, content.length);
    }

    @Override
    public StoredObject upload(String key, InputStream content, String contentType, long contentLength) {
        return put(key, RequestBody.fromInputStream(content, contentLength), contentType, contentLength);
    }

    private StoredObject put(String key, RequestBody body, String contentType, long size) {
        try {
            var request = PutObjectRequest.builder()
                    .bucket(properties.getBucketName())
                    .key(key)
                    .contentType(contentType)
                    .build();
            var response = s3Client.putObject(request, body);
            return new StoredObject(key, response.eTag(), size);
        } catch (S3Exception e) {
            throw translate(e, key);
        }
    }

    @Override
    public byte[] download(String key) {
        try (ResponseInputStream<GetObjectResponse> stream = s3Client.getObject(
                GetObjectRequest.builder()
                        .bucket(properties.getBucketName())
                        .key(key)
                        .build())) {
            return stream.readAllBytes();
        } catch (NoSuchKeyException | NoSuchBucketException e) {
            throw new ResourceNotFoundException("File not found: " + key, NOT_FOUND_ERROR_CODE, e);
        } catch (S3Exception e) {
            throw translate(e, key);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to read file: " + key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(properties.getBucketName())
                    .key(key)
                    .build());
        } catch (S3Exception e) {
            throw translate(e, key);
        }
    }

    @Override
    public boolean exists(String key) {
        return head(key).isPresent();
    }

    @Override
    public Optional<StoredObject> head(String key) {
        try {
            HeadObjectResponse response = s3Client.headObject(HeadObjectRequest.builder()
                    .bucket(properties.getBucketName())
                    .key(key)
                    .build());
            return Optional.of(new StoredObject(key, response.eTag(), response.contentLength()));
        } catch (NoSuchKeyException | NoSuchBucketException e) {
            return Optional.empty();
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return Optional.empty();
            }
            throw translate(e, key);
        }
    }

    @Override
    public String createPresignedUploadUrl(String key, String contentType, Duration expiresIn) {
        var putRequest = PutObjectRequest.builder()
                .bucket(properties.getBucketName())
                .key(key)
                .contentType(contentType)
                .build();
        PutObjectPresignRequest presignRequest = PutObjectPresignRequest.builder()
                .signatureDuration(expiresIn)
                .putObjectRequest(putRequest)
                .build();
        PresignedPutObjectRequest presigned = presigner.presignPutObject(presignRequest);
        return presigned.url().toString();
    }

    @Override
    public String resolveAccessUrl(String key, Duration expiresIn) {
        if (StringUtils.hasText(properties.getPublicBaseUrl())) {
            String base = properties.getPublicBaseUrl().replaceAll("/+$", "");
            return base + "/" + key;
        }
        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(expiresIn)
                .getObjectRequest(GetObjectRequest.builder()
                        .bucket(properties.getBucketName())
                        .key(key)
                        .build())
                .build();
        PresignedGetObjectRequest presigned = presigner.presignGetObject(presignRequest);
        return presigned.url().toString();
    }

    @Override
    public boolean hasPublicAccessUrl() {
        return StringUtils.hasText(properties.getPublicBaseUrl());
    }

    private RuntimeException translate(S3Exception e, String key) {
        if (e instanceof NoSuchKeyException || e instanceof NoSuchBucketException
                || e.statusCode() == 404) {
            return new ResourceNotFoundException("File not found: " + key, NOT_FOUND_ERROR_CODE, e);
        }
        return new FileStorageException("Storage operation failed for key: " + key, e);
    }
}
