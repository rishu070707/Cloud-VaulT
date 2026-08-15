package com.cloudvault.storage;

import java.io.InputStream;
import java.time.Duration;
import java.util.List;

public interface StorageService {
    String upload(String key, InputStream inputStream, long size, String contentType);
    InputStream download(String key);
    void delete(String key);
    boolean exists(String key);
    String createMultipartUpload(String key);
    String uploadPart(String uploadId, String key, int partNumber, InputStream inputStream, long size);
    void completeMultipartUpload(String uploadId, String key, List<UploadedPart> parts);
    void abortMultipartUpload(String uploadId, String key);
    String generatePresignedUrl(String key, Duration ttl);

    record UploadedPart(int partNumber, String eTag) {}
}
