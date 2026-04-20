package com.agent.infrastructure.parser;

import com.agent.domain.model.knowledge.Document;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.UUID;

/**
 * PDF 文档解析器
 *
 * 依赖: Apache PDFBox
 * <dependency>
 *     <groupId>org.apache.pdfbox</groupId>
 *     <artifactId>pdfbox</artifactId>
 *     <version>3.0.0</version>
 * </dependency>
 */
@Slf4j
@Component
public class PdfDocumentParser implements DocumentParser {

    @Override
    public Document parse(InputStream inputStream, String filename) {
        try {
            // TODO: 使用 PDFBox 解析 PDF
            // PDDocument pdfDocument = PDDocument.load(inputStream);
            // PDFTextStripper stripper = new PDFTextStripper();
            // String content = stripper.getText(pdfDocument);
            // PDDocumentInformation info = pdfDocument.getDocumentInformation();

            String content = ""; // 实际解析的内容

            Document document = new Document();
            document.setId(UUID.randomUUID().toString());
            document.setTitle(filename);
            document.setContent(content);
            document.setType(Document.DocumentType.PDF);
            document.setCreatedAt(LocalDateTime.now());
            document.setStatus(Document.DocumentStatus.PENDING);

            HashMap<String, Object> metadata = new HashMap<>();
            // metadata.put("author", info.getAuthor());
            // metadata.put("pageCount", pdfDocument.getNumberOfPages());
            document.setMetadata(metadata);

            log.info("解析PDF文件成功: {}", filename);
            return document;

        } catch (Exception e) {
            log.error("解析PDF文件失败: {}", filename, e);
            throw new RuntimeException("PDF文件解析失败", e);
        }
    }

    @Override
    public boolean supports(String filename) {
        return filename.toLowerCase().endsWith(".pdf");
    }
}
