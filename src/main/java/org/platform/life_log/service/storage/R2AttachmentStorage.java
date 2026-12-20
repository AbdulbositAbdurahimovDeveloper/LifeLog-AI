package org.platform.life_log.service.storage;

import java.time.Duration;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.config.properties.R2Prop;
import org.platform.life_log.exception.StorageException;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 14:00
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class R2AttachmentStorage implements AttachmentStorage {

    private final S3Client s3;
    private final S3Presigner presigner;
    private final R2Prop r2;

    @Override
    public void put(String key, byte[] bytes, String mimeType) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(r2.bucket())
                .key(key)
                .contentType(mimeType)
                .build();
        try {
            s3.putObject(request, RequestBody.fromBytes(bytes));
        } catch (SdkException e) {
            throw failure("put", key, e);
        }
    }

    @Override
    public byte[] get(String key) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(r2.bucket())
                .key(key)
                .build();
        try {
            return s3.getObjectAsBytes(request).asByteArray();
        } catch (SdkException e) {
            throw failure("get", key, e);
        }
    }

    @Override
    public void delete(String key) {
        try {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(r2.bucket()).key(key).build());
        } catch (SdkException e) {
            throw failure("delete", key, e);
        }
    }

    @Override
    public String presignedGetUrl(String key, Duration ttl) {
        GetObjectRequest request = GetObjectRequest.builder().bucket(r2.bucket()).key(key).build();
        try {
            return presigner.presignGetObject(GetObjectPresignRequest.builder()
                    .signatureDuration(ttl)
                    .getObjectRequest(request)
                    .build()).url().toString();
        } catch (SdkException e) {
            throw failure("presign", key, e);
        }
    }

    // Bucket R2'da oldindan yaratilgan: bu yerda faqat ulanish tekshiriladi, xato ilovani to'xtatmaydi
    @EventListener(ApplicationReadyEvent.class)
    public void checkBucket() {
        try {
            s3.headBucket(HeadBucketRequest.builder().bucket(r2.bucket()).build());
        } catch (SdkException e) {
            log.warn(
                    "R2 bucket check failed. bucket={}, error={}, status={}",
                    r2.bucket(),
                    e.getClass().getSimpleName(),
                    statusOf(e));
        }
    }

    // SDK xabari o'rniga faqat amal, kalit, xato turi va status: maxfiy qiymat tushmaydi
    private StorageException failure(String operation, String key, SdkException e) {
        String message = "R2 %s failed. key=%s, error=%s, status=%d"
                .formatted(operation, key, e.getClass().getSimpleName(), statusOf(e));
        return new StorageException(message, e);
    }

    private int statusOf(SdkException e) {
        return e instanceof S3Exception s ? s.statusCode() : -1;
    }
}
