package asia.lynne.aiassistantbackend.controller;

import asia.lynne.aiassistantbackend.dto.ApiResponse;
import asia.lynne.aiassistantbackend.service.DocumentIngestionService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文档管理控制器
 * 提供文档上传和摄取功能
 * 所有接口需要 ADMIN 角色才能访问
 *
 * @author LingLed
 * @version 1.0
 */
@Slf4j
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Validated
@PreAuthorize("hasRole('ADMIN')")
public class DocumentController {

    private final DocumentIngestionService documentIngestionService;

    /**
     * 上传单个文本文件
     * 接收 UTF-8 编码的文本文件，解析并加载到向量数据库
     *
     * @param file 上传的文本文件
     * @return 处理结果
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> uploadDocument(
            @RequestParam("file") @NotEmpty(message = "文件不能为空") MultipartFile file) {

        // 验证文件类型
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("text/")) {
            return ApiResponse.error(400, "只支持文本文件");
        }

        // 验证文件大小（限制为 10MB）
        if (file.getSize() > 10 * 1024 * 1024) {
            return ApiResponse.error(400, "文件大小不能超过 10MB");
        }

        int count = documentIngestionService.ingestDocument(file);
        return ApiResponse.success("文档上传成功，共处理 " + count + " 个文件", file.getOriginalFilename());
    }

    /**
     * 批量上传文本文件
     * 接收多个 UTF-8 编码的文本文件，解析并加载到向量数据库
     *
     * @param files 上传的文本文件列表
     * @return 处理结果
     */
    @PostMapping(value = "/upload/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> uploadDocuments(
            @RequestParam("files") @NotEmpty(message = "文件列表不能为空") List<MultipartFile> files) {

        if (files.size() > 10) {
            return ApiResponse.error(400, "一次最多上传 10 个文件");
        }

        int successCount = documentIngestionService.ingestDocuments(files);
        int failCount = files.size() - successCount;

        String message = String.format("批量上传完成：成功 %d 个，失败 %d 个", successCount, failCount);
        return ApiResponse.success(message, "总计: " + files.size() + " 个文件");
    }

    /**
     * 直接上传文本内容
     * 接收 UTF-8 编码的文本内容，解析并加载到向量数据库
     *
     * @param request.content 文本内容
     * @param request.fileName 文件名（用于元数据）
     * @return 处理结果
     */
    @PostMapping(value = "/upload/text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<String> uploadTextContent(
            @RequestBody @Validated TextContentRequest request) {

        if (request.getContent().length() > 10 * 1024 * 1024) {
            return ApiResponse.error(400, "文本内容不能超过 10MB");
        }

        documentIngestionService.ingestTextContent(request.getContent(), request.getFileName());
        return ApiResponse.success("文本内容上传成功", request.getFileName());
    }

    /**
     * 文本内容请求 DTO
     */
    @Setter
    @Getter
    public static class TextContentRequest {
        @NotBlank(message = "文本内容不能为空")
        private String content;

        @NotBlank(message = "文件名不能为空")
        private String fileName;

    }
}