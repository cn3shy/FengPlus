package com.fengplus.system.service.impl;

import com.fengplus.common.exception.BusinessException;
import com.fengplus.system.config.FengPlusProperties;
import com.fengplus.system.entity.FileRecord;
import com.fengplus.system.mapper.FileMapper;
import com.fengplus.system.service.FileService;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class FileServiceImpl implements FileService {

    private static final long MAX_SIZE = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXT = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private static final Map<String, String> MIME_BY_EXT = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp",
            "gif", "image/gif"
    );

    private final FileMapper fileMapper;
    private final FengPlusProperties properties;

    public FileServiceImpl(FileMapper fileMapper, FengPlusProperties properties) {
        this.fileMapper = fileMapper;
        this.properties = properties;
    }

    @Override
    public Map<String, Object> upload(Long userId, boolean admin, String originalName,
                                      String contentType, byte[] data, String scope) {
        if (data == null || data.length == 0) {
            throw BusinessException.badRequest("请选择图片");
        }
        if (data.length > MAX_SIZE) {
            throw BusinessException.badRequest("图片大小不能超过 10MB");
        }
        String ext = extensionOf(originalName);
        if (!ALLOWED_EXT.contains(ext)) {
            throw BusinessException.badRequest("仅支持 jpg、png、webp、gif 图片");
        }
        String normalizedType = normalizeMime(contentType, ext);
        if (!normalizedType.startsWith("image/")) {
            throw BusinessException.badRequest("仅支持上传图片文件");
        }
        boolean publicFile = "goods".equalsIgnoreCase(scope);
        if (publicFile && !admin) {
            throw BusinessException.forbidden("只有管理员可以上传商品图片");
        }

        String folder = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String filename = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        String relativePath = folder + "/" + filename;
        Path baseDir = Path.of(properties.uploadDir() == null || properties.uploadDir().isBlank()
                ? "./uploads" : properties.uploadDir()).toAbsolutePath().normalize();
        Path target = baseDir.resolve(relativePath).normalize();
        if (!target.startsWith(baseDir)) {
            throw BusinessException.badRequest("文件路径不正确");
        }
        try {
            Files.createDirectories(target.getParent());
            Files.write(target, data);
        } catch (IOException exception) {
            throw new IllegalStateException("保存文件失败", exception);
        }

        FileRecord record = new FileRecord();
        record.setUserId(userId);
        record.setOriginalName(originalName == null ? filename : truncate(originalName, 255));
        record.setStoredPath(relativePath);
        record.setContentType(normalizedType);
        record.setSizeBytes((long) data.length);
        record.setIsPublic(publicFile ? 1 : 0);
        record.setCreatedAt(LocalDateTime.now());
        fileMapper.insert(record);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", record.getId());
        result.put("url", "/api/files/" + record.getId());
        result.put("originalName", record.getOriginalName());
        result.put("contentType", record.getContentType());
        result.put("size", record.getSizeBytes());
        return result;
    }

    @Override
    public Map<String, Object> getFile(Long fileId, Long userId, boolean admin) {
        FileRecord record = fileMapper.selectById(fileId);
        if (record == null) {
            throw BusinessException.notFound("图片不存在");
        }
        boolean publicFile = Integer.valueOf(1).equals(record.getIsPublic());
        boolean owner = Objects.equals(record.getUserId(), userId);
        if (!publicFile && !owner && !admin) {
            throw BusinessException.forbidden("无权访问该图片");
        }
        return toFileData(record);
    }

    @Override
    public Map<String, Object> getOwnedFileForAi(Long userId, Long fileId) {
        FileRecord record = fileMapper.selectById(fileId);
        if (record == null || !Objects.equals(record.getUserId(), userId)) {
            throw BusinessException.notFound("图片不存在");
        }
        return toFileData(record);
    }

    @Override
    public List<Map<String, Object>> requireOwnedFiles(Long userId, List<Long> fileIds) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (fileIds == null) {
            return result;
        }
        for (Long fileId : fileIds) {
            if (fileId == null) {
                throw BusinessException.badRequest("图片编号不正确");
            }
            FileRecord record = fileMapper.selectById(fileId);
            if (record == null || !Objects.equals(record.getUserId(), userId)) {
                throw BusinessException.badRequest("图片不存在或无权使用");
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", record.getId());
            item.put("url", "/api/files/" + record.getId());
            item.put("contentType", record.getContentType());
            result.add(item);
        }
        return result;
    }

    private Map<String, Object> toFileData(FileRecord record) {
        Path baseDir = Path.of(properties.uploadDir() == null || properties.uploadDir().isBlank()
                ? "./uploads" : properties.uploadDir()).toAbsolutePath().normalize();
        Path path = baseDir.resolve(record.getStoredPath()).normalize();
        if (!path.startsWith(baseDir) || !Files.exists(path)) {
            throw BusinessException.notFound("图片不存在");
        }
        byte[] data;
        try {
            data = Files.readAllBytes(path);
        } catch (IOException exception) {
            throw new IllegalStateException("读取文件失败", exception);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", record.getId());
        result.put("contentType", record.getContentType());
        result.put("originalName", record.getOriginalName());
        result.put("data", data);
        return result;
    }

    private static String extensionOf(String originalName) {
        if (originalName == null) {
            return "";
        }
        int dot = originalName.lastIndexOf('.');
        if (dot < 0 || dot == originalName.length() - 1) {
            return "";
        }
        return originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String normalizeMime(String contentType, String ext) {
        String fallback = MIME_BY_EXT.getOrDefault(ext, "application/octet-stream");
        if (contentType == null || contentType.isBlank()
                || "application/octet-stream".equalsIgnoreCase(contentType)) {
            return fallback;
        }
        int semicolon = contentType.indexOf(';');
        String value = (semicolon >= 0 ? contentType.substring(0, semicolon) : contentType)
                .trim().toLowerCase(Locale.ROOT);
        return value.startsWith("image/") ? value : fallback;
    }

    private static String truncate(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max);
    }
}
