package com.example.informationsystemslab1.config;

import com.example.informationsystemslab1.storage.S3ImportFileStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.EnvironmentVariableCredentialsProvider;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

import java.net.URI;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "app.storage.s3.enabled", havingValue = "true")
public class S3Config {

    @Bean
    S3Client s3Client(
            @Value("${app.storage.s3.endpoint}") URI endpoint,
            @Value("${app.storage.s3.region}") String region
    ) {
        return S3Client.builder()
                .endpointOverride(endpoint)
                .region(Region.of(region))
                .forcePathStyle(true)
                .credentialsProvider(EnvironmentVariableCredentialsProvider.create())
                .httpClientBuilder(UrlConnectionHttpClient.builder())
                .build();
    }

    @Bean
    S3ImportFileStorage s3ImportFileStorage(S3Client s3Client, @Value("${app.storage.s3.bucket}") String bucket) {
        return new S3ImportFileStorage(s3Client, bucket);
    }
}
