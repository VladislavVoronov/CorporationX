package school.faang.user_service.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import school.faang.user_service.exception.S3ServiceException;
import school.faang.user_service.service.S3Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Slf4j
@RequiredArgsConstructor
@Service
public class S3ServiceImpl implements S3Service {

    private final S3Client s3Client;

    public String uploadFile(
            String file,
            String bucketName,
            String key) {

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucketName)
                .key(key + ".svg")
                .contentType("image/svg+xml")
                .build();

        try {
            s3Client.putObject(
                    request,
                    RequestBody.fromString(file));
        } catch (RuntimeException e) {
            throw new S3ServiceException("Ошибка внешнего сервиса S3. Невозможно передать файл.");
        }

        return key + ".svg";
    }

    @Override
    public byte[] getFile(String bucketName, String key) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key + ".svg")
                .build();

        byte[] bytes;

        try {
            bytes = s3Client.getObjectAsBytes(request).asByteArray();
        } catch (RuntimeException e) {
            throw new S3ServiceException("Ошибка внешнего сервиса S3. Невозможно получить файл.");
        }

        return bytes;
    }
}