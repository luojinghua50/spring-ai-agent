package com.agent.domain.model.knowledge;

import lombok.Data;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 文档领域模型
 * 表示导入到知识库的原始文档
 */
@Data
public class Document {
    /** 文档唯一标识 */
    private String id;

    /** 文档标题 */
    private String title;

    /** 文档的完整文本内容 */
    private String content;

    /** 文档类型 */
    private DocumentType type;

    /** 文档来源URL或文件路径 */
    private String sourceUrl;

    /** 文档元数据，如作者、页数、创建日期等 */
    private Map<String, Object> metadata;

    /** 文档创建时间 */
    private LocalDateTime createdAt;

    /** 文档最后更新时间 */
    private LocalDateTime updatedAt;

    /** 文档处理状态 */
    private DocumentStatus status;

    /**
     * 文档类型枚举
     */
    public enum DocumentType {
        /** PDF文档 */
        PDF,
        /** Word文档 */
        WORD,
        /** 纯文本文件 */
        TXT,
        /** Markdown文档 */
        MARKDOWN,
        /** HTML网页 */
        HTML,
        /** Excel表格 */
        EXCEL
    }

    /**
     * 文档处理状态枚举
     */
    public enum DocumentStatus {
        /** 待处理 */
        PENDING,
        /** 处理中 */
        PROCESSING,
        /** 处理完成 */
        COMPLETED,
        /** 处理失败 */
        FAILED
    }
}
