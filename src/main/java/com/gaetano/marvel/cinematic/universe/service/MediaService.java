package com.gaetano.marvel.cinematic.universe.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.zip.CRC32;

@Service
public class MediaService {

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final S3Client s3Client;

    @Value("${garage.s3.bucket}")
    private String bucket;

    public MediaService(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    public String uploadPoster(long movieId, MultipartFile file) throws IOException {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Il file caricato è vuoto");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("La dimensione del file è maggiore di 5 MB");
        }

        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Nome del file non valido");
        }

        fileName = fileName.toLowerCase(Locale.ROOT);

        boolean validFormat =
                ((fileName.endsWith(".jpg") || fileName.endsWith(".jpeg"))
                        && Objects.equals(contentType, "image/jpeg")) ||
                        (fileName.endsWith(".png")
                                && Objects.equals(contentType, "image/png")) ||
                        (fileName.endsWith(".webp")
                                && Objects.equals(contentType, "image/webp"));

        if (!validFormat) {
            throw new IllegalArgumentException("Estensione e Content-Type non coerenti");
        }

        byte[] fileBytes = file.getBytes();

        CRC32 crc32 = new CRC32();
        crc32.update(fileBytes);

        String checksum = Base64.getEncoder().encodeToString(
                ByteBuffer.allocate(4)
                        .putInt((int) crc32.getValue())
                        .array()
        );

        boolean isJpeg = fileBytes.length >= 3 &&
                (fileBytes[0] & 0xFF) == 0xFF &&
                (fileBytes[1] & 0xFF) == 0xD8 &&
                (fileBytes[2] & 0xFF) == 0xFF;

        byte[] pngSignature = {
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };

        boolean isPng = fileBytes.length >= pngSignature.length;

        for (int i = 0; isPng && i < pngSignature.length; i++) {
            isPng = fileBytes[i] == pngSignature[i];
        }

        boolean isWebp = fileBytes.length >= 12 &&
                fileBytes[0] == 0x52 &&
                fileBytes[1] == 0x49 &&
                fileBytes[2] == 0x46 &&
                fileBytes[3] == 0x46 &&
                fileBytes[8] == 0x57 &&
                fileBytes[9] == 0x45 &&
                fileBytes[10] == 0x42 &&
                fileBytes[11] == 0x50;

        boolean validContent =
                (isJpeg && Objects.equals(contentType, "image/jpeg")) ||
                        (isPng && Objects.equals(contentType, "image/png")) ||
                        (isWebp && Objects.equals(contentType, "image/webp"));

        if (!validContent) {
            throw new IllegalArgumentException(
                    "Il contenuto del file non corrisponde al formato dichiarato"
            );
        }

        String extension = fileName.substring(fileName.lastIndexOf("."));
        String newFileName = UUID.randomUUID() + extension;

        String key = "movies/" + movieId + "/poster/" + newFileName;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .checksumCRC32(checksum)
                .build();

        RequestBody requestBody = RequestBody.fromBytes(fileBytes);

        s3Client.putObject(request, requestBody);

        return key;
    }

    public ResponseBytes<GetObjectResponse> downloadPoster(String key) {

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        return s3Client.getObjectAsBytes(request);
    }
}
