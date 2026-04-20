package com.agent.infrastructure.parser;

import com.agent.domain.model.knowledge.Document;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.UUID;

/**
 * Word 文档解析器
 *
 * 依赖: Apache POI
 * <dependency>
 *     <groupId>org.apache.poi</groupId>
 *     <artifactId>poi-ooxml</artifactId>
 *     <version>5.2.3</version>
 * </dependency>
 */
@Slf4j
@Component
public class WordDocumentParser implements DocumentParser {

    @Override
    public Document parse(InputStream inputStream, String filename) {
        try {
            // TODO: 使用 Apache POI 解析 Word
            // XWPFDocument docx = new XWPFDocument(inputStream);
            // XWPFWordExtractor extractor = new XWPFWordExtractor(docx);
            // String content = extractor.getText();

            String content = ""; // 实际解析的内容

            Document document = new Document();
            document.setId(UUID.randomUUID().toString());
            document.setTitle(filename);
            document.setContent(content);
            document.setType(Document.DocumentType.WORD);
            document.setCreatedAt(LocalDateTime.now());
            document.setStatus(Document.DocumentStatus.PENDING);
            document.setMetadata(new HashMap<>());

            log.info("解析Word文件成功: {}", filename);
            return document;

        } catch (Exception e) {
            log.error("解析Word文件失败: {}", filename, e);
            throw new RuntimeException("Word文件解析失败", e);
        }
    }

    @Override
    public boolean supports(String filename) {
        String lower = filename.toLowerCase();
        return lower.endsWith(".docx") || lower.endsWith(".doc");
    }
}
