package com.agent.infrastructure.parser;

import com.agent.domain.model.knowledge.Document;

import java.io.InputStream;

/**
 * 文档解析器接口
 */
public interface DocumentParser {
    Document parse(InputStream inputStream, String filename);
    boolean supports(String filename);
}
