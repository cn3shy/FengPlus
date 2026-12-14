package com.fengplus.system.controller;

import com.fengplus.common.api.ApiResponse;
import com.fengplus.common.auth.AuthContext;
import com.fengplus.common.exception.BusinessException;
import com.fengplus.system.dto.FileUploadResponse;
import com.fengplus.system.service.FileService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/upload")
    public ApiResponse<FileUploadResponse> upload(@RequestParam("file") MultipartFile file,
                                                  @RequestParam(required = false) String scope) {
        Long userId = AuthContext.requireUserId();
        if (file == null || file.isEmpty()) {
            throw BusinessException.badRequest("请选择要上传的图片");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException exception) {
            throw BusinessException.badRequest("读取上传文件失败");
        }
        Map<String, Object> result = fileService.upload(userId, AuthContext.isAdmin(),
                file.getOriginalFilename(), file.getContentType(), data, scope);
        FileUploadResponse response = new FileUploadResponse(
                ((Number) result.get("id")).longValue(),
                String.valueOf(result.get("url")),
                String.valueOf(result.get("originalName")),
                String.valueOf(result.get("contentType")),
                ((Number) result.get("size")).longValue()
        );
        return ApiResponse.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<byte[]> read(@PathVariable Long id) {
        Long userId = AuthContext.requireUserId();
        Map<String, Object> file = fileService.getFile(id, userId, AuthContext.isAdmin());
        byte[] data = (byte[]) file.get("data");
        String contentType = String.valueOf(file.get("contentType"));
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .cacheControl(CacheControl.maxAge(1, TimeUnit.HOURS).cachePrivate())
                .header("X-Content-Type-Options", "nosniff")
                .body(data);
    }
}
