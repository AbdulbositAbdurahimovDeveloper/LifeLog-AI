package org.platform.life_log.service.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.platform.life_log.config.properties.R2Prop;
import org.platform.life_log.exception.StorageException;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

/**
 * Created by: Abdulbosit
 * DateTime: 12/9/26 14:30
 */
class R2AttachmentStorageTest {

    private static final String BUCKET = "test-bucket";
    private static final String KEY = "users/1/2026/12/5.jpg";

    private S3Client s3;
    private R2AttachmentStorage storage;

    @BeforeEach
    void setUp() {
        s3 = mock(S3Client.class);
        storage = new R2AttachmentStorage(s3, mock(S3Presigner.class), new R2Prop("http://localhost", "key", "secret", BUCKET));
    }

    @Test
    void putSendsBucketKeyAndContentType() {
        storage.put(KEY, new byte[] {1, 2, 3}, "image/jpeg");

        ArgumentCaptor<PutObjectRequest> request = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(request.capture(), any(RequestBody.class));
        assertThat(request.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(request.getValue().key()).isEqualTo(KEY);
        assertThat(request.getValue().contentType()).isEqualTo("image/jpeg");
    }

    @Test
    void getReturnsStoredBytes() {
        byte[] bytes = {4, 5, 6};
        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenReturn(ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), bytes));

        assertThat(storage.get(KEY)).isEqualTo(bytes);

        ArgumentCaptor<GetObjectRequest> request = ArgumentCaptor.forClass(GetObjectRequest.class);
        verify(s3).getObjectAsBytes(request.capture());
        assertThat(request.getValue().bucket()).isEqualTo(BUCKET);
        assertThat(request.getValue().key()).isEqualTo(KEY);
    }

    @Test
    void putWrapsServiceError() {
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().statusCode(403).message("secret-details").build());

        assertThatThrownBy(() -> storage.put(KEY, new byte[] {1}, "image/jpeg"))
                .isInstanceOf(StorageException.class)
                .hasMessageContaining("put")
                .hasMessageContaining(KEY)
                .hasMessageContaining("403")
                .hasMessageNotContaining("secret-details")
                .hasCauseInstanceOf(S3Exception.class);
    }

    @Test
    void getWrapsClientError() {
        when(s3.getObjectAsBytes(any(GetObjectRequest.class)))
                .thenThrow(SdkClientException.create("no route"));

        assertThatThrownBy(() -> storage.get(KEY))
                .isInstanceOf(StorageException.class)
                .hasMessageContaining("get")
                .hasCauseInstanceOf(SdkClientException.class);
    }

    @Test
    void bucketCheckFailureIsNotThrown() {
        when(s3.headBucket(any(HeadBucketRequest.class)))
                .thenThrow(S3Exception.builder().statusCode(404).message("no bucket").build());

        assertThatCode(() -> storage.checkBucket()).doesNotThrowAnyException();
    }
}
