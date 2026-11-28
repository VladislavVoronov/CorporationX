package school.faang.user_service.service;

public interface S3Service {

    String uploadFile( String multipartFile, String bucketName, String key);

    byte[] getFile(String bucketName, String key);
}
