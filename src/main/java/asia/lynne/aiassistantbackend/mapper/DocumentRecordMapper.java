package asia.lynne.aiassistantbackend.mapper;

import asia.lynne.aiassistantbackend.entity.DocumentRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 文档记录 Mapper 接口
 *
 * @author LingLed
 * @version 1.0
 */
@Mapper
public interface DocumentRecordMapper {
    
    /**
     * 插入文档记录
     *
     * @param documentRecord 文档记录
     * @return 影响行数
     */
    int insert(DocumentRecord documentRecord);
    
    /**
     * 根据用户 ID 查询文档列表
     *
     * @param userId 用户 ID
     * @return 文档列表
     */
    List<DocumentRecord> findByUserId(@Param("userId") Long userId);
    
    /**
     * 根据用户 ID 和状态查询文档列表
     *
     * @param userId 用户 ID
     * @param status 状态
     * @return 文档列表
     */
    List<DocumentRecord> findByUserIdAndStatus(@Param("userId") Long userId, @Param("status") Integer status);
    
    /**
     * 根据用户 ID 查询全局文档列表
     *
     * @param userId 用户 ID
     * @return 全局文档列表
     */
    List<DocumentRecord> findGlobalDocuments(@Param("userId") Long userId);
    
    /**
     * 根据 ID 查询文档记录
     *
     * @param id 文档 ID
     * @return 文档记录
     */
    DocumentRecord findById(@Param("id") Long id);
    
    /**
     * 根据 ID 删除文档记录（软删除）
     *
     * @param id 文档 ID
     * @return 影响行数
     */
    int deleteById(@Param("id") Long id);
    
    /**
     * 根据用户 ID 删除所有文档记录（软删除）
     *
     * @param userId 用户 ID
     * @return 影响行数
     */
    int deleteByUserId(@Param("userId") Long userId);
    
    /**
     * 统计用户的文档数量
     *
     * @param userId 用户 ID
     * @return 文档数量
     */
    int countByUserId(@Param("userId") Long userId);
}