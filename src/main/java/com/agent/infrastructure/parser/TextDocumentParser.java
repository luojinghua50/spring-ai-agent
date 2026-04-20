package com.agent.infrastructure.parser;

import com.agent.domain.model.knowledge.Document;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * 文本文件解析器
 */
@Slf4j
@Component
public class TextDocumentParser implements DocumentParser {

    @Override
    public Document parse(InputStream inputStream, String filename) {
        try {
            String content = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))
                    .lines()
                    .collect(Collectors.joining("\n"));

            Document document = new Document();
            document.setId(UUID.randomUUID().toString());
            document.setTitle(filename);
            document.setContent(content);
            document.setType(Document.DocumentType.TXT);
            document.setMetadata(new HashMap<>());
            document.setCreatedAt(LocalDateTime.now());
            document.setStatus(Document.DocumentStatus.PENDING);

            log.info("解析文本文件成功: {}, 内容长度: {}", filename, content.length());
            return document;

        } catch (Exception e) {
            log.error("解析文本文件失败: {}", filename, e);
            throw new RuntimeException("文本文件解析失败", e);
        }
    }

    @Override
    public boolean supports(String filename) {
        return filename.toLowerCase().endsWith(".txt") ||
               filename.toLowerCase().endsWith(".md");
    }
}
