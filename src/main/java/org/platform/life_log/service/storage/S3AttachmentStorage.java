package org.platform.life_log.service.storage;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
@Slf4j
@RequiredArgsConstructor
public class S3AttachmentStorage implements AttachmentStorage {

    private final S3Client s3;
    private final String bucket;
    // MinIO uchun true: Amazon'da bucket qo'lda yaratiladi
    private final boolean createBucketIfMissing;

    @Override
    public void put(String key, byte[] bytes, String mimeType) {
        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(mimeType)
                .build();
        s3.putObject(request, RequestBody.fromBytes(bytes));
    }

    @Override
    public byte[] get(String key) {
        return s3.getObjectAsBytes(b -> b.bucket(bucket).key(key)).asByteArray();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void ensureBucket() {
        if (!createBucketIfMissing) {
            return;
        }
        try {
            try {
                s3.headBucket(b -> b.bucket(bucket));
            } catch (NoSuchBucketException e) {
                s3.createBucket(b -> b.bucket(bucket));
                log.info("S3 bucket created. bucket={}", bucket);
            }
        } catch (RuntimeException e) {
            log.warn(
                    "S3 bucket bootstrap failed. bucket={}, error={}, status={}",
                    bucket,
                    e.getClass().getSimpleName(),
                    e instanceof S3Exception s ? s.statusCode() : -1);
        }
    }
}
