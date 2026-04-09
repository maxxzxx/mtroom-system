package com.mtroom.system.room.service;

import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.config.UploadProperties;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalFileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final UploadProperties uploadProperties;

    public LocalFileStorageService(UploadProperties uploadProperties) {
        this.uploadProperties = uploadProperties;
    }

    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(getRoomUploadDir());
        } catch (IOException e) {
            throw new RuntimeException("初始化上传目录失败", e);
        }
    }

    public String storeRoomImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "请上传图片文件");
        }
        String extension = getExtension(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "仅支持 jpg/jpeg/png/webp/gif 格式");
        }
        String fileName = LocalDate.now() + "-" + UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path target = getRoomUploadDir().resolve(fileName);
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR.getCode(), "图片上传失败，请稍后重试");
        }
        return "/uploads/rooms/" + fileName;
    }

    private Path getRoomUploadDir() {
        return Paths.get(uploadProperties.getBaseDir(), "rooms").toAbsolutePath().normalize();
    }

    private String getExtension(String originalName) {
        if (originalName == null || !originalName.contains(".")) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "文件扩展名无效");
        }
        String ext = originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        if (ext.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "文件扩展名无效");
        }
        return ext;
    }
}
