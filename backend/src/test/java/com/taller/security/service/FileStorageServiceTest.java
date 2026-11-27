package com.taller.security.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

class FileStorageServiceTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void storesTenMegabyteCustomerPhotoLocallyWhenCloudinaryIsNotConfigured() {
        FileStorageService storageService = new FileStorageService(temporaryDirectory.toString(), "");
        MockMultipartFile photo = new MockMultipartFile(
                "photo",
                "accepted.jpg",
                "image/jpeg",
                new byte[10 * 1024 * 1024]
        );

        String storedPath = storageService.saveRequiredCustomerPhoto(photo);

        assertThat(storedPath).startsWith("customers/");
        assertThat(temporaryDirectory.resolve(storedPath)).exists();
    }

    @Test
    void rejectsCustomerPhotoLargerThanTenMegabytes() {
        FileStorageService storageService = new FileStorageService("target/test-uploads", "");
        MockMultipartFile photo = new MockMultipartFile(
                "photo",
                "large.jpg",
                "image/jpeg",
                new byte[(10 * 1024 * 1024) + 1]
        );

        assertThatThrownBy(() -> storageService.saveRequiredCustomerPhoto(photo))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("La foto no debe superar 10 MB");
    }
}
