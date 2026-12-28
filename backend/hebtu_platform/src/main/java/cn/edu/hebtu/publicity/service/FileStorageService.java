package cn.edu.hebtu.publicity.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * 本地文件存储服务。
 */
public interface FileStorageService {

    UploadResult upload(MultipartFile file, String bizType);

    UploadResult uploadPdf(MultipartFile file);

    record UploadResult(String fileName, String originalName, String fileUrl, Long fileSize, String storageKey) {
    }
}
