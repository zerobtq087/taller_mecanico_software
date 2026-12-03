package com.taller.security.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FileStorageService {
    private static final long MAX_IMAGE_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");
    private final Path root;
    private final Cloudinary cloudinary;

    public FileStorageService(
            @Value("${app.storage.upload-dir:../storage/uploads}") String uploadDir,
            @Value("${app.storage.cloudinary-url:}") String cloudinaryUrl
    ) {
        this.root = Path.of(uploadDir).toAbsolutePath().normalize();
        this.cloudinary = cloudinaryUrl == null || cloudinaryUrl.isBlank()
                ? null
                : new Cloudinary(cloudinaryUrl);
    }

    public String saveWorkshopPhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        return saveImage(file, "workshops", "No se pudo guardar la foto del taller");
    }

    public String saveRequiredCustomerPhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("La foto del cliente es obligatoria");
        }
        return saveImage(file, "customers", "No se pudo guardar la foto del cliente");
    }

    public String saveOptionalCustomerPhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        return saveImage(file, "customers", "No se pudo guardar la foto del cliente");
    }

    /** Guarda evidencia de recepción de una orden en Cloudinary o disco local. */
    public String saveOrderPhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Selecciona una foto de la orden");
        }
        return saveImage(file, "service-orders", "No se pudo guardar la foto de la orden");
    }

    /** Resuelve una evidencia local o una URL HTTPS de Cloudinary para mostrarla sin exponer rutas de disco. */
    public StoredImage openStoredImage(String storedPath) {
        if (storedPath != null && storedPath.startsWith("https://")) {
            return new StoredImage(null, null, URI.create(storedPath));
        }
        try {
            Path file = root.resolve(storedPath == null ? "" : storedPath).normalize();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                throw new IllegalArgumentException("La fotografía no está disponible");
            }
            String detectedType = Files.probeContentType(file);
            MediaType mediaType = detectedType == null ? MediaType.APPLICATION_OCTET_STREAM : MediaType.parseMediaType(detectedType);
            return new StoredImage(new FileSystemResource(file), mediaType, null);
        } catch (IOException exception) {
            throw new IllegalArgumentException("La fotografía no está disponible");
        }
    }

    /** Lee una evidencia para incluir una miniatura en el comprobante de su orden. */
    public Optional<byte[]> readStoredImage(String storedPath) {
        try {
            if (storedPath != null && storedPath.startsWith("https://")) {
                URI uri = URI.create(storedPath);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || !"res.cloudinary.com".equalsIgnoreCase(uri.getHost())) {
                    return Optional.empty();
                }
                URLConnection connection = uri.toURL().openConnection();
                connection.setConnectTimeout(3000);
                connection.setReadTimeout(5000);
                try (InputStream input = connection.getInputStream()) {
                    return Optional.of(readImageBytes(input));
                }
            }
            Path file = root.resolve(storedPath == null ? "" : storedPath).normalize();
            if (!file.startsWith(root) || !Files.isRegularFile(file)) {
                return Optional.empty();
            }
            try (InputStream input = Files.newInputStream(file)) {
                return Optional.of(readImageBytes(input));
            }
        } catch (Exception exception) {
            return Optional.empty();
        }
    }

    private byte[] readImageBytes(InputStream input) throws IOException {
        byte[] bytes = input.readNBytes((int) MAX_IMAGE_BYTES + 1);
        if (bytes.length > MAX_IMAGE_BYTES) {
            throw new IOException("La fotografía excede el tamaño permitido");
        }
        return bytes;
    }

    private String saveImage(MultipartFile file, String folder, String errorMessage) {
        validateImage(file);
        if (cloudinary != null) {
            return saveImageInCloudinary(file, folder, errorMessage);
        }
        try {
            Path targetDir = root.resolve(folder).normalize();
            Files.createDirectories(targetDir);
            String extension = resolveExtension(file.getOriginalFilename(), file.getContentType());
            String filename = UUID.randomUUID() + extension;
            Path target = targetDir.resolve(filename).normalize();
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, target, StandardCopyOption.REPLACE_EXISTING);
            }
            return root.relativize(target).toString().replace('\\', '/');
        } catch (IOException exception) {
            throw new IllegalArgumentException(errorMessage);
        }
    }

    /**
     * Sube solo imágenes validadas cuando CLOUDINARY_URL está configurada. La base
     * de datos recibe la URL HTTPS de entrega, nunca el contenido binario.
     */
    private String saveImageInCloudinary(MultipartFile file, String folder, String errorMessage) {
        try {
            var result = cloudinary.uploader().upload(file.getBytes(), ObjectUtils.asMap(
                    "resource_type", "image",
                    "asset_folder", "taller-mecanico/" + folder,
                    "use_filename", false,
                    "unique_filename", true,
                    "overwrite", false
            ));
            Object secureUrl = result.get("secure_url");
            if (secureUrl == null || secureUrl.toString().isBlank()) {
                throw new IOException("Cloudinary no devolvió una URL de entrega");
            }
            return secureUrl.toString();
        } catch (IOException | RuntimeException exception) {
            throw new IllegalArgumentException(errorMessage);
        }
    }

    private void validateImage(MultipartFile file) {
        String contentType = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!ALLOWED_IMAGE_TYPES.contains(contentType)) {
            throw new IllegalArgumentException("La foto debe ser una imagen valida");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new IllegalArgumentException("La foto no debe superar 10 MB");
        }
    }

    private String resolveExtension(String originalName, String contentType) {
        String name = originalName == null ? "" : originalName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return ".jpg";
        if (name.endsWith(".png")) return ".png";
        if (name.endsWith(".webp")) return ".webp";
        if (name.endsWith(".gif")) return ".gif";
        return switch (contentType == null ? "" : contentType.toLowerCase(Locale.ROOT)) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
    }

    public record StoredImage(Resource resource, MediaType mediaType, URI redirectUri) { }
}
