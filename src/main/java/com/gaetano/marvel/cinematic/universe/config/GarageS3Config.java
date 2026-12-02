package com.gaetano.marvel.cinematic.universe.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.ListBucketsResponse;

import java.net.URI;

@Configuration
public class GarageS3Config {

    @Value("${garage.s3.endpoint}")
    private String endpoint;

    @Value("${garage.s3.region}")
    private String region;

    @Value("${garage.s3.bucket}")
    private String bucket;

    @Value("${garage.s3.access-key}")
    private String accessKey;

    @Value("${garage.s3.secret-key}")
    private String secretKey;

    @Bean
    public S3Client s3Client() {
        return S3Client.builder()
                .region(Region.of(region))
                .endpointOverride(URI.create(endpoint))
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(accessKey, secretKey)
                        )
                )
                .serviceConfiguration(
                        S3Configuration.builder()
                                .pathStyleAccessEnabled(true)
                                .build()
                )
                .build();
    }

    @Bean
    public CommandLineRunner testGarageConnection(S3Client s3Client) {
        return args -> {
            ListBucketsResponse response = s3Client.listBuckets();

            response.buckets().forEach(bucket ->
                    System.out.println("Bucket: " + bucket.name())
            );
        };
    }
}
