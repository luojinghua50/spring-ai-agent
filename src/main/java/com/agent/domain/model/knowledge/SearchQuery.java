package com.agent.domain.model.knowledge;

import lombok.Data;
import java.util.Map;

/**
 * 检索查询模型
 * 封装语义检索的查询参数
 */
@Data
public class SearchQuery {
    /** 用户的查询文本 */
    private String query;

    /** 返回的最相关结果数量，默认5个 */
    private int topK = 5;

    /** 相似度阈值，低于此值的结果将被过滤，范围 0-1，默认0.7 */
    private double similarityThreshold = 0.7;

    /** 元数据过滤条件，如 {"documentType": "PDF", "language": "zh-CN"} */
    private Map<String, Object> filters;

    /** 是否启用重排序（Rerank）以提升结果准确性，默认启用 */
    private boolean enableRerank = true;

    /** 是否启用混合检索（向量 + 关键词），默认禁用 */
    private boolean enableHybridSearch = false;

    /** 文档类型过滤 */
    private String documentType;

    /** 日期范围过滤（开始） */
    private String dateFrom;

    /** 日期范围过滤（结束） */
    private String dateTo;

    /** 标签过滤 */
    private String[] tags;
}
