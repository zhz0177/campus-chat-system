package org.example.design.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

/**
 * 文件传输控制器
 * 提供文件上传和下载接口
 * 增强版：包含文件大小限制、类型验证、DoS 防护
 */
@RestController
@RequestMapping("/api/file")
public class FileController {

    private static final Logger logger = LoggerFactory.getLogger(FileController.class);

    // 安全配置：文件大小限制（50MB，低于 application.properties 中的 100MB 配置）
    private static final long MAX_FILE_SIZE = 50 * 1024 * 1024; // 50MB

    // 安全配置：允许的文件扩展名白名单
    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".txt", ".pdf", ".doc", ".docx", ".xls", ".xlsx", ".ppt", ".pptx",
            ".jpg", ".jpeg", ".png", ".gif", ".bmp",
            ".zip", ".rar", ".7z",
            ".mp3", ".mp4", ".avi", ".mov"
    ));

    // 安全配置：禁止的危险文件扩展名黑名单
    private static final Set<String> FORBIDDEN_EXTENSIONS = new HashSet<>(Arrays.asList(
            ".exe", ".bat", ".cmd", ".sh", ".jar", ".war",
            ".jsp", ".asp", ".aspx", ".php", ".js"
    ));

    // 安全配置：最大文件名长度
    private static final int MAX_FILENAME_LENGTH = 255;

    @Value("${file.upload.path:uploads/}")
    private String uploadPath;

    /**
     * 文件上传接口
     */
    @PostMapping("/upload")
    public ResponseEntity<Map<String, Object>> uploadFile(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "senderUsername", required = false) String senderUsername,
            @RequestParam(value = "receiverUsername", required = false) String receiverUsername) {

        Map<String, Object> response = new HashMap<>();

        try {
            // 安全验证1：检查文件是否为空
            if (file.isEmpty()) {
                response.put("success", false);
                response.put("message", "上传文件为空");
                return ResponseEntity.badRequest().body(response);
            }

            // 安全验证2：文件大小限制（防止 DoS 攻击）
            if (file.getSize() > MAX_FILE_SIZE) {
                logger.warn("文件大小超过限制: {} bytes (最大: {} bytes)", file.getSize(), MAX_FILE_SIZE);
                response.put("success", false);
                response.put("message", "文件大小超过限制 (最大 50MB)");
                return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE).body(response);
            }

            // 获取原始文件名
            String originalFilename = file.getOriginalFilename();

            // 安全验证3：文件名有效性检查
            if (originalFilename == null || originalFilename.isEmpty()) {
                response.put("success", false);
                response.put("message", "文件名无效");
                return ResponseEntity.badRequest().body(response);
            }

            // 安全验证4：文件名长度限制
            if (originalFilename.length() > MAX_FILENAME_LENGTH) {
                logger.warn("文件名过长: {} chars", originalFilename.length());
                response.put("success", false);
                response.put("message", "文件名过长");
                return ResponseEntity.badRequest().body(response);
            }

            // 安全验证5：文件扩展名检查
            String fileExtension = "";
            if (originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf(".")).toLowerCase();
            }

            // 检查是否为禁止的危险文件类型
            if (FORBIDDEN_EXTENSIONS.contains(fileExtension)) {
                logger.warn("尝试上传危险文件类型: ", fileExtension);
                response.put("success", false);
                response.put("message", "不允许上传此类型的文件");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            logger.info("开始上传文件: {}, 大小: {} bytes", originalFilename, file.getSize());

            // 生成唯一文件名（UUID + 原始扩展名）
            String uniqueFilename = UUID.randomUUID().toString() + fileExtension;

            // 确保上传目录存在
            File uploadDir = new File(uploadPath);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
                logger.info("创建上传目录: {}", uploadPath);
            }

            // 保存文件到本地
            Path filePath = Paths.get(uploadPath, uniqueFilename);
            Files.write(filePath, file.getBytes());

            logger.info("文件保存成功: {}", filePath.toAbsolutePath());

            // 生成下载URL
            String downloadUrl = "/api/file/download/" + uniqueFilename;

            // 返回成功响应
            response.put("success", true);
            response.put("message", "文件上传成功");
            response.put("fileName", originalFilename);
            response.put("fileSize", file.getSize());
            response.put("fileType", file.getContentType());
            response.put("downloadUrl", downloadUrl);
            response.put("uniqueFilename", uniqueFilename);
            response.put("senderUsername", senderUsername);
            response.put("receiverUsername", receiverUsername);
            response.put("timestamp", System.currentTimeMillis());

            return ResponseEntity.ok(response);

        } catch (IOException e) {
            logger.error("文件上传失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "文件上传失败: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        } catch (Exception e) {
            logger.error("未知错误: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "系统错误: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 文件下载接口
     */
    @GetMapping("/download/{filename:.+}")
    public ResponseEntity<byte[]> downloadFile(@PathVariable String filename) {
        try {
            // 构建文件路径
            Path filePath = Paths.get(uploadPath, filename);
            File file = filePath.toFile();

            // 检查文件是否存在
            if (!file.exists()) {
                logger.warn("文件不存在: {}", filename);
                return ResponseEntity.notFound().build();
            }

            // 读取文件内容
            byte[] fileContent = Files.readAllBytes(filePath);

            // 设置响应头
            return ResponseEntity.ok()
                    .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                    .header("Content-Type", "application/octet-stream")
                    .body(fileContent);

        } catch (IOException e) {
            logger.error("文件下载失败: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * 获取文件信息
     */
    @GetMapping("/info/{filename:.+}")
    public ResponseEntity<Map<String, Object>> getFileInfo(@PathVariable String filename) {
        Map<String, Object> response = new HashMap<>();

        try {
            Path filePath = Paths.get(uploadPath, filename);
            File file = filePath.toFile();

            if (!file.exists()) {
                response.put("success", false);
                response.put("message", "文件不存在");
                return ResponseEntity.notFound().build();
            }

            response.put("success", true);
            response.put("fileName", filename);
            response.put("fileSize", file.length());
            response.put("lastModified", file.lastModified());
            response.put("downloadUrl", "/api/file/download/" + filename);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("获取文件信息失败: ", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "获取文件信息失败");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * 删除文件（可选功能）
     */
    @DeleteMapping("/delete/{filename:.+}")
    public ResponseEntity<Map<String, Object>> deleteFile(@PathVariable String filename) {
        Map<String, Object> response = new HashMap<>();

        try {
            Path filePath = Paths.get(uploadPath, filename);
            File file = filePath.toFile();

            if (!file.exists()) {
                response.put("success", false);
                response.put("message", "文件不存在");
                return ResponseEntity.notFound().build();
            }

            if (file.delete()) {
                response.put("success", true);
                response.put("message", "文件删除成功");
                logger.info("文件删除成功: {}", filename);
                return ResponseEntity.ok(response);
            } else {
                response.put("success", false);
                response.put("message", "文件删除失败");
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
            }

        } catch (Exception e) {
            logger.error("删除文件失败: {}", e.getMessage(), e);
            response.put("success", false);
            response.put("message", "删除文件失败");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
