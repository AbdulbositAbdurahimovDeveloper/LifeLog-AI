package org.platform.life_log.config.storage;

import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.platform.life_log.config.properties.AppProp;
import org.platform.life_log.service.storage.S3AttachmentStorage;
import org.platform.life_log.service.storage.UnconfiguredAttachmentStorage;
import org.platform.life_log.service.storage.contract.AttachmentStorage;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * Created by: Abdulbosit
 * DateTime: 12/6/26 23:50
 */
@Configuration
@RequiredArgsConstructor
public class S3Config {

    private final AppProp appProp;

    @Bean
    public AttachmentStorage attachmentStorage() {
        AppProp.S3 s3 = appProp.getS3();
        if (s3.getBucket().isBlank()) {
            return new UnconfiguredAttachmentStorage();
        }
        boolean customEndpoint = !s3.getEndpoint().isBlank();
        var builder = S3Client.builder()
                .region(Region.of(s3.getRegion().isBlank() ? "us-east-1" : s3.getRegion()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(s3.getAccessKey(), s3.getSecretKey())));
        if (customEndpoint) {
            builder.endpointOverride(URI.create(s3.getEndpoint()))
                    .forcePathStyle(true)
                    // MinIO yangi SDK'ning standart checksum'larini qabul qilmaydi
                    .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                    .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED);
        }
        return new S3AttachmentStorage(builder.build(), s3.getBucket(), customEndpoint);
    }
}
