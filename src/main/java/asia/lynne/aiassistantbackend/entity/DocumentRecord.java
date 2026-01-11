package asia.lynne.aiassistantbackend.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 文档记录实体类
 * 用于存储用户上传的文档信息，文件保存在磁盘上，数据库只保存路径引用
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentRecord {
    
    /**
     * 文档记录 ID
     */
    private Long id;
    
    /**
     * 用户 ID
     */
    private Long userId;
    
    /**
     * 文件名
     */
    private String fileName;
    
    /**
     * 文件存储路径（磁盘上的完整路径）
     */
    private String filePath;
    
    /**
     * 文件大小（字节）
     */
    private Long fileSize;
    
    /**
     * 文件类型（MIME 类型）
     * 例如：application/pdf, text/plain, text/markdown, application/vnd.openxmlformats-officedocument.wordprocessingml.document
     */
    private String fileType;
    
    /**
     * 是否为全局文档
     * true: 全局文档，所有用户可见
     * false: 用户私有文档，仅上传者可见
     */
    private Boolean isGlobal;
    
    /**
     * 文档唯一标识（UUID）
     * 用于向量数据库中的元数据过滤和文件名
     */
    private String documentId;
    
    /**
     * 状态
     * 1: 正常
     * 0: 已删除（软删除）
     */
    private Integer status;
    
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
}