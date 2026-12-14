package com.fengplus.system.service;

import java.util.List;
import java.util.Map;

public interface FileService {

    Map<String, Object> upload(Long userId, boolean admin, String originalName,
                               String contentType, byte[] data, String scope);

    Map<String, Object> getFile(Long fileId, Long userId, boolean admin);

    Map<String, Object> getOwnedFileForAi(Long userId, Long fileId);

    List<Map<String, Object>> requireOwnedFiles(Long userId, List<Long> fileIds);
}
