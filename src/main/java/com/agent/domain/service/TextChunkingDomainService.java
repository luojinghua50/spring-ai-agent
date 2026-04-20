package com.agent.domain.service;

import com.agent.domain.model.knowledge.Document;
import com.agent.domain.model.knowledge.DocumentChunk;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 文本分块领域服务
 *
 * 分块策略：
 * 1. 固定大小分块（Fixed-size Chunking）
 * 2. 句子边界分块（Sentence Boundary）
 * 3. 段落分块（Paragraph Chunking）
 * 4. 语义分块（Semantic Chunking）
 */
@Slf4j
@Service
public class TextChunkingDomainService {

    private static final int DEFAULT_CHUNK_SIZE = 500;
    private static final int DEFAULT_OVERLAP = 50;

    /**
     * 固定大小分块（带重叠）
     */
    public List<DocumentChunk> chunkByFixedSize(Document document, int chunkSize, int overlap) {
        List<DocumentChunk> chunks = new ArrayList<>();
        String content = document.getContent();
        int start = 0;
        int index = 0;

        while (start < content.length()) {
            int end = Math.min(start + chunkSize, content.length());

            // 尝试在句子边界处切分
            if (end < content.length()) {
                int sentenceEnd = findSentenceBoundary(content, end);
                if (sentenceEnd > start) {
                    end = sentenceEnd;
                }
            }

            String chunkContent = content.substring(start, end).trim();
            if (!chunkContent.isEmpty()) {
                DocumentChunk chunk = createChunk(document, chunkContent, index++, start, end);
                chunks.add(chunk);
            }

            start = end - overlap;
            if (start >= content.length()) break;
        }

        log.info("文档 {} 分块完成，共 {} 个分块", document.getId(), chunks.size());
        return chunks;
    }

    /**
     * 段落分块
     */
    public List<DocumentChunk> chunkByParagraph(Document document) {
        List<DocumentChunk> chunks = new ArrayList<>();
        String content = document.getContent();
        String[] paragraphs = content.split("\n\n+");

        int position = 0;
        for (int i = 0; i < paragraphs.length; i++) {
            String paragraph = paragraphs[i].trim();
            if (!paragraph.isEmpty()) {
                // 如果段落太长，进一步分块
                if (paragraph.length() > DEFAULT_CHUNK_SIZE * 2) {
                    List<DocumentChunk> subChunks = chunkByFixedSize(
                        createTempDocument(document, paragraph),
                        DEFAULT_CHUNK_SIZE,
                        DEFAULT_OVERLAP
                    );
                    chunks.addAll(subChunks);
                } else {
                    DocumentChunk chunk = createChunk(document, paragraph, i, position, position + paragraph.length());
                    chunks.add(chunk);
                }
            }
            position += paragraph.length() + 2;
        }

        log.info("文档 {} 按段落分块完成，共 {} 个分块", document.getId(), chunks.size());
        return chunks;
    }

    /**
     * 智能分块（结合多种策略）
     */
    public List<DocumentChunk> chunkIntelligently(Document document) {
        // 根据文档类型选择最佳分块策略
        return switch (document.getType()) {
            case PDF, WORD -> chunkByParagraph(document);
            case MARKDOWN -> chunkByMarkdownSection(document);
            case TXT -> chunkByFixedSize(document, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
            default -> chunkByFixedSize(document, DEFAULT_CHUNK_SIZE, DEFAULT_OVERLAP);
        };
    }

    /**
     * Markdown 按章节分块
     */
    private List<DocumentChunk> chunkByMarkdownSection(Document document) {
        List<DocumentChunk> chunks = new ArrayList<>();
        String content = document.getContent();
        String[] lines = content.split("\n");

        StringBuilder currentSection = new StringBuilder();
        int chunkIndex = 0;
        int startPos = 0;
        String currentHeader = "";

        for (String line : lines) {
            if (line.startsWith("#")) {
                // 遇到新标题，保存前一个章节
                if (currentSection.length() > 0) {
                    DocumentChunk chunk = createChunk(
                        document,
                        currentSection.toString().trim(),
                        chunkIndex++,
                        startPos,
                        startPos + currentSection.length()
                    );
                    chunk.getMetadata().put("section", currentHeader);
                    chunks.add(chunk);

                    startPos += currentSection.length();
                    currentSection = new StringBuilder();
                }
                currentHeader = line;
            }
            currentSection.append(line).append("\n");
        }

        // 保存最后一个章节
        if (currentSection.length() > 0) {
            DocumentChunk chunk = createChunk(
                document,
                currentSection.toString().trim(),
                chunkIndex,
                startPos,
                startPos + currentSection.length()
            );
            chunk.getMetadata().put("section", currentHeader);
            chunks.add(chunk);
        }

        return chunks;
    }

    private DocumentChunk createChunk(Document document, String content, int index, int start, int end) {
        DocumentChunk chunk = new DocumentChunk();
        chunk.setId(document.getId() + "_chunk_" + index);
        chunk.setDocumentId(document.getId());
        chunk.setContent(content);
        chunk.setChunkIndex(index);
        chunk.setStartPosition(start);
        chunk.setEndPosition(end);

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("documentTitle", document.getTitle());
        metadata.put("documentType", document.getType().name());
        metadata.put("sourceUrl", document.getSourceUrl());
        metadata.put("chunkLength", content.length());
        chunk.setMetadata(metadata);

        return chunk;
    }

    private int findSentenceBoundary(String text, int position) {
        String[] sentenceEnders = {"。", "！", "？", ".", "!", "?"};
        int bestPos = position;

        for (int i = position; i < Math.min(position + 100, text.length()); i++) {
            for (String ender : sentenceEnders) {
                if (text.substring(i, Math.min(i + ender.length(), text.length())).equals(ender)) {
                    return i + ender.length();
                }
            }
        }
        return bestPos;
    }

    private Document createTempDocument(Document original, String content) {
        Document temp = new Document();
        temp.setId(original.getId());
        temp.setTitle(original.getTitle());
        temp.setContent(content);
        temp.setType(original.getType());
        return temp;
    }
}
