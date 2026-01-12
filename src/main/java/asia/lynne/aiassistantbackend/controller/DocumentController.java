package asia.lynne.aiassistantbackend.controller;

import asia.lynne.aiassistantbackend.dto.ApiResponse;
import asia.lynne.aiassistantbackend.entity.DocumentRecord;
import asia.lynne.aiassistantbackend.mapper.DocumentRecordMapper;
import asia.lynne.aiassistantbackend.service.DocumentIngestionService;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.comparison.IsEqualTo;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * 文档管理控制器
 * 提供文档上传、查询、下载和删除功能
 * 支持用户独立知识库和全局知识库
 * 文件保存在磁盘上，数据库只保存路径引用
 *
 * @author LingLed
 * @version 2.0
 */
@Slf4j
@RestController
@RequestMapping("/api/documents")
@RequiredArgsConstructor
@Validated
public class DocumentController {

    private final DocumentIngestionService documentIngestionService;
    private final DocumentRecordMapper documentRecordMapper;
    private final EmbeddingStore<?> embeddingStore;

    /**
     * 上传单个文件（用户私有文档）
     * 支持 TXT、Markdown、PDF 格式
     * 所有认证用户都可以上传自己的私有文档
     *
     * @param file 上传的文件
     * @return 处理结果
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> uploadDocument(
            @RequestParam("file") @NotEmpty(message = "文件不能为空") MultipartFile file) {

        // 验证文件大小（限制为 10MB）
        if (file.getSize() > 10 * 1024 * 1024) {
            return ApiResponse.error(400, "文件大小不能超过 10MB");
        }

        // 验证文件类型（只支持 TXT、Markdown、PDF）
        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename().toLowerCase();
        boolean isSupportedType = false;

        if (contentType != null) {
            isSupportedType = contentType.equals("text/plain") ||
                           contentType.equals("text/markdown") ||
                           contentType.equals("application/pdf");
        }

        // 根据文件扩展名再次验证
        if (!isSupportedType) {
            isSupportedType = fileName.endsWith(".txt") ||
                           fileName.endsWith(".md") ||
                           fileName.endsWith(".pdf");
        }

        if (!isSupportedType) {
            return ApiResponse.error(400, "不支持的文件类型，仅支持 TXT、Markdown 和 PDF 格式");
        }

        int count = documentIngestionService.ingestDocument(file, false);
        return ApiResponse.success("文档上传成功，共处理 " + count + " 个文件", file.getOriginalFilename());
    }

    /**
     * 批量上传文件（用户私有文档）
     * 支持 TXT、Markdown、PDF 格式
     * 所有认证用户都可以上传自己的私有文档
     *
     * @param files 上传的文件列表
     * @return 处理结果
     */
    @PostMapping(value = "/upload/batch", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<String> uploadDocuments(
            @RequestParam("files") @NotEmpty(message = "文件列表不能为空") List<MultipartFile> files) {

        if (files.size() > 10) {
            return ApiResponse.error(400, "一次最多上传 10 个文件");
        }

        // 验证每个文件的类型和大小
        for (MultipartFile file : files) {
            // 验证文件大小（限制为 10MB）
            if (file.getSize() > 10 * 1024 * 1024) {
                return ApiResponse.error(400, "文件 " + file.getOriginalFilename() + " 大小超过 10MB");
            }

            // 验证文件类型（只支持 TXT、Markdown、PDF）
            String contentType = file.getContentType();
            String fileName = file.getOriginalFilename().toLowerCase();
            boolean isSupportedType = false;

            if (contentType != null) {
                isSupportedType = contentType.equals("text/plain") ||
                               contentType.equals("text/markdown") ||
                               contentType.equals("application/pdf");
            }

            // 根据文件扩展名再次验证
            if (!isSupportedType) {
                isSupportedType = fileName.endsWith(".txt") ||
                               fileName.endsWith(".md") ||
                               fileName.endsWith(".pdf");
            }

            if (!isSupportedType) {
                return ApiResponse.error(400, "不支持的文件类型，仅支持 TXT、Markdown 和 PDF 格式");
            }
        }

        int successCount = documentIngestionService.ingestDocuments(files);
        int failCount = files.size() - successCount;

        String message = String.format("批量上传完成：成功 %d 个，失败 %d 个", successCount, failCount);
        return ApiResponse.success(message, "总计: " + files.size() + " 个文件");
    }

    /**
     * 直接上传文本内容（用户私有文档）
     * 接收 UTF-8 编码的文本内容，解析并加载到向量数据库
     * 所有认证用户都可以上传自己的私有文档
     *
     * @param request.content 文本内容
     * @param request.fileName 文件名（用于元数据和保存文件）
     * @return 处理结果
     */
    @PostMapping(value = "/upload/text", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<String> uploadTextContent(
            @RequestBody @Validated TextContentRequest request) {

        if (request.getContent().length() > 10 * 1024 * 1024) {
            return ApiResponse.error(400, "文本内容不能超过 10MB");
        }

        documentIngestionService.ingestTextContent(request.getContent(), request.getFileName(), false);
        return ApiResponse.success("文本内容上传成功", request.getFileName());
    }

    /**
     * 上传全局文档
     * 支持 TXT、Markdown、PDF 格式
     * 全局文档对所有用户可见，仅管理员可上传
     *
     * @param file 上传的文件
     * @return 处理结果
     */
    @PostMapping(value = "/upload/global", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<String> uploadGlobalDocument(
            @RequestParam("file") @NotEmpty(message = "文件不能为空") MultipartFile file) {

        // 验证文件大小（限制为 10MB）
        if (file.getSize() > 10 * 1024 * 1024) {
            return ApiResponse.error(400, "文件大小不能超过 10MB");
        }

        // 验证文件类型（只支持 TXT、Markdown、PDF）
        String contentType = file.getContentType();
        String fileName = file.getOriginalFilename().toLowerCase();
        boolean isSupportedType = false;

        if (contentType != null) {
            isSupportedType = contentType.equals("text/plain") ||
                           contentType.equals("text/markdown") ||
                           contentType.equals("application/pdf");
        }

        // 根据文件扩展名再次验证
        if (!isSupportedType) {
            isSupportedType = fileName.endsWith(".txt") ||
                           fileName.endsWith(".md") ||
                           fileName.endsWith(".pdf");
        }

        if (!isSupportedType) {
            return ApiResponse.error(400, "不支持的文件类型，仅支持 TXT、Markdown 和 PDF 格式");
        }

        int count = documentIngestionService.ingestDocument(file, true);
        return ApiResponse.success("全局文档上传成功，共处理 " + count + " 个文件", file.getOriginalFilename());
    }

    /**
     * 获取当前用户的文档列表
     * 返回用户上传的所有文档（包括私有和全局）
     *
     * @param userDetails 用户认证信息
     * @return 文档列表
     */
    @GetMapping("/list")
    public ApiResponse<List<DocumentRecord>> getUserDocuments(
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Long userId = getUserIdFromUserDetails(userDetails);
        
        // 查询用户的所有文档（包括私有和全局）
        List<DocumentRecord> documents = documentRecordMapper.findByUserIdAndStatus(userId, 1);
        
        log.info("用户 {} 获取文档列表，共 {} 个文档", userId, documents.size());
        return ApiResponse.success(documents);
    }

    /**
     * 获取全局文档列表
     * 返回所有全局文档（仅管理员可访问）
     *
     * @param userDetails 用户认证信息
     * @return 全局文档列表
     */
    @GetMapping("/list/global")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<List<DocumentRecord>> getGlobalDocuments(
            @AuthenticationPrincipal UserDetails userDetails) {
        
        // 查询所有全局文档
        List<DocumentRecord> documents = documentRecordMapper.findGlobalDocuments(0L);
        
        log.info("管理员获取全局文档列表，共 {} 个文档", documents.size());
        return ApiResponse.success(documents);
    }

    /**
     * 获取文档信息
     * 返回指定文档的基本信息（不包括文件内容）
     *
     * @param id 文档 ID
     * @param userDetails 用户认证信息
     * @return 文档信息
     */
    @GetMapping("/{id}")
    public ApiResponse<DocumentRecord> getDocumentInfo(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Long userId = getUserIdFromUserDetails(userDetails);
        
        // 查询文档
        DocumentRecord document = documentRecordMapper.findById(id);
        
        if (document == null) {
            return ApiResponse.error(404, "文档不存在");
        }
        
        // 权限检查：只能查看自己的文档或全局文档
        if (!document.getUserId().equals(userId) && !document.getIsGlobal()) {
            return ApiResponse.error(403, "无权访问该文档");
        }
        
        log.info("用户 {} 获取文档信息: {}", userId, document.getFileName());
        return ApiResponse.success(document);
    }

    /**
     * 下载文档
     * 返回指定文档的文件内容
     *
     * @param id 文档 ID
     * @param userDetails 用户认证信息
     * @return 文件内容
     */
    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Long userId = getUserIdFromUserDetails(userDetails);
        
        // 查询文档
        DocumentRecord document = documentRecordMapper.findById(id);
        
        if (document == null) {
            return ResponseEntity.notFound().build();
        }
        
        // 权限检查：只能下载自己的文档或全局文档
        if (!document.getUserId().equals(userId) && !document.getIsGlobal()) {
            return ResponseEntity.status(403).build();
        }
        
        try {
            Path filePath = Paths.get(document.getFilePath());
            Resource resource = new FileSystemResource(filePath);
            
            if (!resource.exists()) {
                log.error("文件不存在: {}", document.getFilePath());
                return ResponseEntity.notFound().build();
            }
            
            // 确定文件类型
            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            if (document.getFileType() != null) {
                try {
                    mediaType = MediaType.parseMediaType(document.getFileType());
                } catch (Exception e) {
                    log.warn("无法解析文件类型: {}, 使用默认类型", document.getFileType());
                }
            }
            
            // 设置响应头
            HttpHeaders headers = new HttpHeaders();
            headers.add(HttpHeaders.CONTENT_DISPOSITION, 
                    "attachment; filename=\"" + document.getFileName() + "\"");
            headers.setContentType(mediaType);
            
            log.info("用户 {} 下载文档: {}", userId, document.getFileName());
            return ResponseEntity.ok()
                    .headers(headers)
                    .contentLength(resource.contentLength())
                    .body(resource);
            
        } catch (IOException e) {
            log.error("读取文件失败: {}", document.getFilePath(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    /**
     * 删除文档
     * 删除向量数据库中的嵌入数据、磁盘上的文件，并软删除文档记录
     * 用户只能删除自己的文档
     *
     * @param id 文档 ID
     * @param userDetails 用户认证信息
     * @return 删除结果
     */
    @DeleteMapping("/{id}")
    public ApiResponse<String> deleteDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        
        Long userId = getUserIdFromUserDetails(userDetails);
        
        // 查询文档
        DocumentRecord document = documentRecordMapper.findById(id);
        
        if (document == null) {
            return ApiResponse.error(404, "文档不存在");
        }
        
        // 权限检查：只能删除自己的文档
        if (!document.getUserId().equals(userId)) {
            return ApiResponse.error(403, "无权删除该文档");
        }
        
        try {
            // 使用 document_id 过滤删除向量数据
            if (document.getDocumentId() != null && !document.getDocumentId().isEmpty()) {
                try {
                    IsEqualTo filter = new IsEqualTo("document_id", document.getDocumentId());
                    embeddingStore.removeAll(filter);
                    log.info("已从向量数据库删除 document_id 为 {} 的嵌入", document.getDocumentId());
                } catch (Exception e) {
                    log.warn("使用 document_id 删除向量数据失败: {}", e.getMessage());
                }
            }
            
            // 删除磁盘上的文件
            Path filePath = Paths.get(document.getFilePath());
            if (Files.exists(filePath)) {
                Files.delete(filePath);
                log.info("文件已从磁盘删除: {}", document.getFilePath());
            }
            
            // 软删除文档记录
            int count = documentRecordMapper.deleteById(id);
            
            log.info("用户 {} 删除文档: {}, 文档 ID: {}", userId, document.getFileName(), document.getDocumentId());
            return ApiResponse.success("文档删除成功，影响行数: " + count);
            
        } catch (IOException e) {
            log.error("删除文件失败: {}", document.getFilePath(), e);
            return ApiResponse.error(500, "删除文件失败: " + e.getMessage());
        }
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
    
    /**
     * 从 UserDetails 中提取用户 ID
     */
    private Long getUserIdFromUserDetails(UserDetails userDetails) {
        try {
            return Long.parseLong(userDetails.getUsername());
        } catch (NumberFormatException e) {
            log.error("无法从 UserDetails 中解析用户 ID: {}", userDetails.getUsername(), e);
            throw new RuntimeException("用户 ID 格式错误", e);
        }
    }
}