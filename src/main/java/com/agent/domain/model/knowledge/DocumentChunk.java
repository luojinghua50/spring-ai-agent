package com.agent.domain.model.knowledge;

import lombok.Data;
import java.util.Map;

/**
 * 文档分块模型
 * 表示文档经过分块后的一个片段，包含文本内容、向量表示和元数据
 */
@Data
public class DocumentChunk {
    /** 分块唯一标识，格式: {documentId}_chunk_{index} */
    private String id;

    /** 所属文档ID */
    private String documentId;

    /** 分块的文本内容 */
    private String content;

    /** 分块在文档中的序号，从0开始 */
    private int chunkIndex;

    /** 分块在原文档中的起始位置（字符索引） */
    private int startPosition;

    /** 分块在原文档中的结束位置（字符索引） */
    private int endPosition;

    /** 文本的向量表示（Embedding），用于语义检索 */
    private float[] embedding;

    /** 元数据信息，如文档标题、类型、章节等 */
    private Map<String, Object> metadata;

    /** 检索时的相关性得分（余弦相似度），范围 0-1 */
    private double relevanceScore;
}
