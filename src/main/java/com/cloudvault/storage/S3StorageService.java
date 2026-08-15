package com.cloudvault.storage;

import com.cloudvault.config.StorageProperties;
import com.cloudvault.exception.FileStorageException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.io.InputStream;
import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class S3StorageService implements StorageService {

    private final StorageProperties storageProperties;

    private S3Client s3Client() {
        return S3Client.builder()
                .region(Region.of(storageProperties.getRegion()))
                .endpointOverride(URI.create(storageProperties.getEndpoint()))
                .forcePathStyle(true)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(
                        storageProperties.getAccessKey(),
                        storageProperties.getSecretKey())))
                .build();
    }

    @Override
    public String upload(String key, InputStream inputStream, long size, String contentType) {
        try {
            S3Client client = s3Client();
            client.putObject(PutObjectRequest.builder()
                            .bucket(storageProperties.getBucket())
                            .key(key)
                            .contentType(contentType)
                            .contentLength(size)
                            .build(),
                    RequestBody.fromInputStream(inputStream, size));
            return key;
        } catch (Exception ex) {
            throw new FileStorageException("Failed to upload object: " + key, ex);
        }
    }

    @Override
    public InputStream download(String key) {
        try {
            S3Client client = s3Client();
            ResponseInputStream<GetObjectResponse> response = client.getObject(GetObjectRequest.builder()
                    .bucket(storageProperties.getBucket())
                    .key(key)
                    .build());
            return response;
        } catch (Exception ex) {
            throw new FileStorageException("Failed to download object: " + key, ex);
        }
    }

    @Override
    public void delete(String key) {
        try {
            s3Client().deleteObject(DeleteObjectRequest.builder()
                    .bucket(storageProperties.getBucket())
                    .key(key)
                    .build());
        } catch (Exception ex) {
            throw new FileStorageException("Failed to delete object: " + key, ex);
        }
    }

    @Override
    public boolean exists(String key) {
        try {
            s3Client().headBucket(HeadBucketRequest.builder().bucket(storageProperties.getBucket()).build());
            return s3Client().headObject(HeadObjectRequest.builder().bucket(storageProperties.getBucket()).key(key).build()) != null;
        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public String createMultipartUpload(String key) {
        try {
            CreateMultipartUploadResponse response = s3Client().createMultipartUpload(CreateMultipartUploadRequest.builder()
                    .bucket(storageProperties.getBucket())
                    .key(key)
                    .build());
            return response.uploadId();
        } catch (Exception ex) {
            throw new FileStorageException("Failed to create multipart upload for: " + key, ex);
        }
    }

    @Override
    public String uploadPart(String uploadId, String key, int partNumber, InputStream inputStream, long size) {
        try {
            UploadPartResponse response = s3Client().uploadPart(UploadPartRequest.builder()
                            .bucket(storageProperties.getBucket())
                            .key(key)
                            .uploadId(uploadId)
                            .partNumber(partNumber)
                            .build(),
                    RequestBody.fromInputStream(inputStream, size));
            return response.eTag();
        } catch (Exception ex) {
            throw new FileStorageException("Failed to upload part " + partNumber + " for " + key, ex);
        }
    }

    @Override
    public void completeMultipartUpload(String uploadId, String key, List<UploadedPart> parts) {
        try {
            List<CompletedPart> completedParts = new ArrayList<>();
            for (UploadedPart part : parts) {
                completedParts.add(CompletedPart.builder()
                        .partNumber(part.partNumber())
                        .eTag(part.eTag())
                        .build());
            }

            s3Client().completeMultipartUpload(CompleteMultipartUploadRequest.builder()
                    .bucket(storageProperties.getBucket())
                    .key(key)
                    .uploadId(uploadId)
                    .multipartUpload(CompletedMultipartUpload.builder()
                            .parts(completedParts)
                            .build())
                    .build());
        } catch (Exception ex) {
            throw new FileStorageException("Failed to complete multipart upload for: " + key, ex);
        }
    }

    @Override
    public void abortMultipartUpload(String uploadId, String key) {
        try {
            s3Client().abortMultipartUpload(AbortMultipartUploadRequest.builder()
                    .bucket(storageProperties.getBucket())
                    .key(key)
                    .uploadId(uploadId)
                    .build());
        } catch (Exception ex) {
            throw new FileStorageException("Failed to abort multipart upload for: " + key, ex);
        }
    }

    @Override
    public String generatePresignedUrl(String key, Duration ttl) {
        try {
            return s3Client().utilities().getUrl(builder -> builder.bucket(storageProperties.getBucket()).key(key)).toString();
        } catch (Exception ex) {
            throw new FileStorageException("Failed to generate presigned URL for: " + key, ex);
        }
    }
}
