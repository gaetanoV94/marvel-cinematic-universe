
package com.gaetano.marvel.cinematic.universe.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.util.Base64;
import java.util.Iterator;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.zip.CRC32;

@Service
public class MediaService {

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
    private static final long MAX_IMAGE_PIXELS = 20_000_000L;
    private static final int MAX_IMAGE_DIMENSION = 10_000;

    private static final long MAX_VIDEO_SIZE = 100L * 1024 * 1024;

    private final S3Client s3Client;
    private final String bucket;

    public MediaService(
            S3Client s3Client,
            @Value("${garage.s3.bucket}") String bucket
    ) {
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    // =========================
    // POSTER
    // =========================

    public String uploadPoster(long movieId, MultipartFile file) throws IOException {
        return uploadImage(movieId, file, "movies", "poster");
    }

    public String uploadActorImage(long actorId, MultipartFile file) throws IOException {
        return uploadImage(actorId, file, "actors", "image");
    }

    private String uploadImage(
            long ownerId,
            MultipartFile file,
            String resourceType,
            String mediaType
    ) throws IOException {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Il file caricato è vuoto");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "La dimensione del file è maggiore di 5 MB"
            );
        }

        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("Nome del file non valido");
        }

        fileName = fileName.toLowerCase(Locale.ROOT);

        boolean validFormat =
                ((fileName.endsWith(".jpg") || fileName.endsWith(".jpeg"))
                        && Objects.equals(contentType, "image/jpeg"))
                        || (fileName.endsWith(".png")
                        && Objects.equals(contentType, "image/png"))
                        || (fileName.endsWith(".webp")
                        && Objects.equals(contentType, "image/webp"));

        if (!validFormat) {
            throw new IllegalArgumentException(
                    "Estensione e Content-Type non coerenti"
            );
        }

        byte[] fileBytes = file.getBytes();

        validateImageSignature(fileBytes, contentType);

        String expectedFormat = getExpectedImageFormat(fileName);
        validateImage(fileBytes, expectedFormat);

        String extension = fileName.substring(fileName.lastIndexOf("."));
        String newFileName = UUID.randomUUID() + extension;

        String key = resourceType + "/" + ownerId + "/" + mediaType + "/" + newFileName;

        CRC32 crc32 = new CRC32();
        crc32.update(fileBytes);

        String checksum = Base64.getEncoder().encodeToString(
                ByteBuffer.allocate(4)
                        .putInt((int) crc32.getValue())
                        .array()
        );

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .checksumCRC32(checksum)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(fileBytes));

        return key;
    }

    private void validateImageSignature(byte[] fileBytes, String contentType) {

        boolean isJpeg = fileBytes.length >= 3
                && (fileBytes[0] & 0xFF) == 0xFF
                && (fileBytes[1] & 0xFF) == 0xD8
                && (fileBytes[2] & 0xFF) == 0xFF;

        byte[] pngSignature = {
                (byte) 0x89, 0x50, 0x4E, 0x47,
                0x0D, 0x0A, 0x1A, 0x0A
        };

        boolean isPng = fileBytes.length >= pngSignature.length;

        for (int i = 0; isPng && i < pngSignature.length; i++) {
            isPng = fileBytes[i] == pngSignature[i];
        }

        boolean isWebp = fileBytes.length >= 12
                && fileBytes[0] == 0x52
                && fileBytes[1] == 0x49
                && fileBytes[2] == 0x46
                && fileBytes[3] == 0x46
                && fileBytes[8] == 0x57
                && fileBytes[9] == 0x45
                && fileBytes[10] == 0x42
                && fileBytes[11] == 0x50;

        boolean validContent =
                (isJpeg && Objects.equals(contentType, "image/jpeg"))
                        || (isPng && Objects.equals(contentType, "image/png"))
                        || (isWebp && Objects.equals(contentType, "image/webp"));

        if (!validContent) {
            throw new IllegalArgumentException(
                    "Il contenuto del file non corrisponde al formato dichiarato"
            );
        }
    }

    private String getExpectedImageFormat(String fileName) {

        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return "jpeg";
        }

        if (fileName.endsWith(".png")) {
            return "png";
        }

        return "webp";
    }

    private void validateImage(byte[] fileBytes, String expectedFormat) {

        try (ImageInputStream input = ImageIO.createImageInputStream(
                new ByteArrayInputStream(fileBytes))) {

            if (input == null) {
                throw new IllegalArgumentException(
                        "Impossibile leggere il contenuto dell'immagine"
                );
            }

            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException(
                        "Formato immagine non supportato o file non valido"
                );
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(input, true, true);

                String actualFormat = reader.getFormatName()
                        .toLowerCase(Locale.ROOT);

                boolean validFormat = switch (expectedFormat) {
                    case "jpeg" -> actualFormat.equals("jpeg")
                            || actualFormat.equals("jpg");
                    case "png" -> actualFormat.equals("png");
                    case "webp" -> actualFormat.equals("webp");
                    default -> false;
                };

                if (!validFormat) {
                    throw new IllegalArgumentException(
                            "Il formato decodificato non corrisponde a quello dichiarato"
                    );
                }

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                if (width <= 0 || height <= 0
                        || width > MAX_IMAGE_DIMENSION
                        || height > MAX_IMAGE_DIMENSION
                        || (long) width * height > MAX_IMAGE_PIXELS) {

                    throw new IllegalArgumentException(
                            "Dimensioni dell'immagine non consentite"
                    );
                }

                BufferedImage decodedImage = reader.read(0);

                if (decodedImage == null) {
                    throw new IllegalArgumentException(
                            "Impossibile decodificare l'immagine"
                    );
                }

                decodedImage.flush();

            } finally {
                reader.dispose();
            }

        } catch (IllegalArgumentException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException(
                    "Immagine non valida o danneggiata", e
            );
        }
    }

    public ResponseBytes<GetObjectResponse> downloadPoster(String key) {
        return downloadImage(key);
    }

    public ResponseBytes<GetObjectResponse> downloadActorImage(String key) {
        return downloadImage(key);
    }

    private ResponseBytes<GetObjectResponse> downloadImage(String key) {

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        return s3Client.getObjectAsBytes(request);
    }

    public void deletePoster(String key) {
        deleteObject(key);
    }

    public void deleteActorImage(String key) {
        deleteObject(key);
    }

    // =========================
    // TRAILER
    // =========================

    public String uploadTrailer(long movieId, MultipartFile file) throws IOException {

        if (file.isEmpty()) {
            throw new IllegalArgumentException("Il file caricato è vuoto");
        }

        if (file.getSize() > MAX_VIDEO_SIZE) {
            throw new IllegalArgumentException(
                    "La dimensione del trailer supera 100 MB"
            );
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null
                || !fileName.toLowerCase(Locale.ROOT).endsWith(".mp4")) {

            throw new IllegalArgumentException(
                    "Formato non supportato: è consentito solo MP4"
            );
        }

        String contentType = file.getContentType();

        if (!"video/mp4".equals(contentType)) {
            throw new IllegalArgumentException(
                    "Content-Type non valido: è richiesto video/mp4"
            );
        }

        byte[] fileBytes = file.getBytes();

        String newFileName = UUID.randomUUID() + ".mp4";
        String key = "movies/" + movieId + "/trailer/" + newFileName;

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .contentType(contentType)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(fileBytes));

        return key;
    }

    public void deleteTrailer(String key) {
        deleteObject(key);
    }

    public HeadObjectResponse getTrailerMetadata(String key) {

        HeadObjectRequest request = HeadObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        return s3Client.headObject(request);
    }

    public ResponseInputStream<GetObjectResponse> downloadTrailerStream(String key) {
        return getTrailerObject(key, null);
    }

    public ResponseInputStream<GetObjectResponse> downloadTrailerRange(
            String key,
            long start,
            long end
    ) {

        if (start < 0 || end < start) {
            throw new IllegalArgumentException("Range non valido");
        }

        return getTrailerObject(key, "bytes=" + start + "-" + end);
    }

    // =========================
    // PRIVATE S3 METHODS
    // =========================

    private ResponseInputStream<GetObjectResponse> getTrailerObject(
            String key,
            String range
    ) {

        GetObjectRequest.Builder requestBuilder = GetObjectRequest.builder()
                .bucket(bucket)
                .key(key);

        if (range != null) {
            requestBuilder.range(range);
        }

        return s3Client.getObject(requestBuilder.build());
    }

    private void deleteObject(String key) {

        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(key)
                .build();

        s3Client.deleteObject(request);
    }
}
