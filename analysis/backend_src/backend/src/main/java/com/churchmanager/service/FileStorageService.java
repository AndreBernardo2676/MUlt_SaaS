package com.churchmanager.service;

import com.churchmanager.exception.BadRequestException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class FileStorageService {

    @Value("${app.upload.dir:uploads/photos}")
    private String photoDir;

    @Value("${app.upload.allowed-types:image/jpeg,image/png,image/gif,image/webp}")
    private String photoAllowedTypes;

    @Value("${app.upload.max-file-size:5242880}")
    private long photoMaxFileSize;

    @Value("${app.upload.attachment-dir:uploads/attachments}")
    private String attachmentDir;

    @Value("${app.upload.attachment-types:image/jpeg,image/png,image/gif,image/webp,application/pdf}")
    private String attachmentAllowedTypes;

    @Value("${app.upload.attachment-max-file-size:10485760}")
    private long attachmentMaxFileSize;

    private Path photoPath;
    private Path attachmentPath;

    @PostConstruct
    public void init() {
        this.photoPath = createDir(photoDir);
        this.attachmentPath = createDir(attachmentDir);
    }

    private Path createDir(String dir) {
        Path path = Paths.get(dir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(path);
            log.info("Diretório de upload criado/verificado: {}", path);
        } catch (IOException e) {
            throw new RuntimeException("Não foi possível criar o diretório de upload: " + dir, e);
        }
        return path;
    }

    // ==================== FOTOS (membros) ====================

    public String storeFile(MultipartFile file) {
        validateFile(file, photoAllowedTypes, photoMaxFileSize,
                "Tipo de arquivo não permitido. Tipos aceitos: JPG, PNG, GIF, WEBP.");
        return store(file, photoPath, "/uploads/photos/");
    }

    public void deleteFile(String fileUrl) {
        deleteFrom(fileUrl, photoPath);
    }

    // ==================== ANEXOS / COMPROVANTES (financeiro) ====================

    public String storeAttachment(MultipartFile file) {
        validateFile(file, attachmentAllowedTypes, attachmentMaxFileSize,
                "Tipo de arquivo não permitido. Tipos aceitos: JPG, PNG, GIF, WEBP, PDF.");
        return store(file, attachmentPath, "/uploads/attachments/");
    }

    public void deleteAttachment(String fileUrl) {
        deleteFrom(fileUrl, attachmentPath);
    }

    // ==================== HELPERS ====================

    private String store(MultipartFile file, Path targetDir, String urlPrefix) {
        String originalFilename = file.getOriginalFilename();
        String extension = "";
        if (originalFilename != null && originalFilename.contains(".")) {
            extension = originalFilename.substring(originalFilename.lastIndexOf("."));
        }
        String filename = UUID.randomUUID() + extension;

        try {
            Path targetLocation = targetDir.resolve(filename);
            Files.copy(file.getInputStream(), targetLocation, StandardCopyOption.REPLACE_EXISTING);
            log.info("Arquivo salvo: {}", filename);
            return urlPrefix + filename;
        } catch (IOException e) {
            throw new BadRequestException("Erro ao salvar o arquivo: " + e.getMessage());
        }
    }

    private void deleteFrom(String fileUrl, Path baseDir) {
        if (fileUrl == null || fileUrl.isBlank()) return;
        try {
            String filename = fileUrl.substring(fileUrl.lastIndexOf("/") + 1);
            Path filePath = baseDir.resolve(filename);
            Files.deleteIfExists(filePath);
            log.info("Arquivo deletado: {}", filename);
        } catch (IOException e) {
            log.warn("Erro ao deletar arquivo: {}", fileUrl, e);
        }
    }

    private void validateFile(MultipartFile file, String allowedTypes, long maxFileSize, String errorMsg) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Arquivo está vazio.");
        }
        if (file.getSize() > maxFileSize) {
            long maxMb = maxFileSize / (1024 * 1024);
            throw new BadRequestException("Arquivo excede o tamanho máximo de " + maxMb + "MB.");
        }
        String contentType = file.getContentType();
        List<String> allowed = List.of(allowedTypes.split(","));
        if (contentType == null || !allowed.contains(contentType)) {
            throw new BadRequestException(errorMsg);
        }
    }
}
