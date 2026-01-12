package asia.lynne.aiassistantbackend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 分页响应 DTO
 * 用于返回分页数据
 *
 * @author LingLed
 * @version 1.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PageResponse<T> {
    /**
     * 当前页码（从 1 开始）
     */
    private Integer page;

    /**
     * 每页大小
     */
    private Integer pageSize;

    /**
     * 总记录数
     */
    private Long total;

    /**
     * 总页数
     */
    private Integer totalPages;

    /**
     * 数据列表
     */
    private List<T> data;

    /**
     * 创建分页响应
     *
     * @param page     当前页码
     * @param pageSize 每页大小
     * @param total    总记录数
     * @param data     数据列表
     * @return 分页响应
     */
    public static <T> PageResponse<T> of(Integer page, Integer pageSize, Long total, List<T> data) {
        Integer totalPages = (int) Math.ceil((double) total / pageSize);
        return PageResponse.<T>builder()
                .page(page)
                .pageSize(pageSize)
                .total(total)
                .totalPages(totalPages)
                .data(data)
                .build();
    }
}