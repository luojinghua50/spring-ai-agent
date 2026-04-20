package com.agent.infrastructure.nlp;

import com.hankcs.hanlp.HanLP;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 中文分词器
 *
 * 使用 HanLP 进行中文分词，支持：
 * 1. 标准分词
 * 2. 停用词过滤
 */
@Slf4j
@Component
public class ChineseTokenizer {

    /**
     * 停用词集合（简化版）
     */
    private static final Set<String> STOP_WORDS = Set.of(
        "的", "了", "在", "是", "我", "有", "和", "就", "不", "人", "都", "一", "一个",
        "上", "也", "很", "到", "说", "要", "去", "你", "会", "着", "没有", "看", "好",
        "自己", "这", "那", "里", "就是", "可以", "这个", "什么", "吗", "呢", "啊", "吧"
    );

    /**
     * 分词（保留所有词）
     */
    public List<String> tokenize(String text) {
        if (text == null || text.trim().isEmpty()) {
            return List.of();
        }

        try {
            // HanLP.segment() 返回 List<Term>，提取词语
            List<String> words = HanLP.segment(text).stream()
                    .map(term -> term.word)
                    .collect(Collectors.toList());
            return words;
        } catch (Exception e) {
            log.warn("HanLP 分词失败，使用简单分词: {}", e.getMessage());
            return simpleTokenize(text);
        }
    }

    /**
     * 分词并过滤停用词
     */
    public List<String> tokenizeWithStopWords(String text) {
        if (text == null || text.trim().isEmpty()) {
            return List.of();
        }

        try {
            List<String> words = HanLP.segment(text).stream()
                    .map(term -> term.word)
                    .filter(word -> !STOP_WORDS.contains(word))
                    .filter(word -> word.length() > 1 || !isPunctuation(word))
                    .collect(Collectors.toList());
            return words;
        } catch (Exception e) {
            log.warn("HanLP 分词失败，使用简单分词: {}", e.getMessage());
            return simpleTokenizeWithStopWords(text);
        }
    }

    /**
     * 分词并过滤停用词和标点符号（用于关键词检索）
     */
    public Set<String> tokenizeForSearch(String text) {
        if (text == null || text.trim().isEmpty()) {
            return Set.of();
        }

        try {
            Set<String> words = HanLP.segment(text).stream()
                    .map(term -> term.word)
                    .filter(word -> !STOP_WORDS.contains(word))
                    .filter(word -> word.length() > 1)
                    .filter(word -> !isPunctuation(word))
                    .map(String::toLowerCase)
                    .collect(Collectors.toSet());
            return words;
        } catch (Exception e) {
            log.warn("HanLP 分词失败，使用简单分词: {}", e.getMessage());
            return simpleTokenizeForSearch(text);
        }
    }

    /**
     * 判断是否为标点符号
     */
    private boolean isPunctuation(String word) {
        return word.matches("[\\p{Punct}\\s]+");
    }

    /**
     * 简单分词（降级方案）
     */
    private List<String> simpleTokenize(String text) {
        return Arrays.stream(text.split("[\\s\\p{Punct}]+"))
                .filter(word -> !word.isEmpty())
                .collect(Collectors.toList());
    }

    /**
     * 简单分词 + 停用词过滤（降级方案）
     */
    private List<String> simpleTokenizeWithStopWords(String text) {
        return Arrays.stream(text.split("[\\s\\p{Punct}]+"))
                .filter(word -> !word.isEmpty())
                .filter(word -> !STOP_WORDS.contains(word))
                .filter(word -> word.length() > 1)
                .collect(Collectors.toList());
    }

    /**
     * 简单分词用于搜索（降级方案）
     */
    private Set<String> simpleTokenizeForSearch(String text) {
        return Arrays.stream(text.split("[\\s\\p{Punct}]+"))
                .filter(word -> !word.isEmpty())
                .filter(word -> !STOP_WORDS.contains(word))
                .filter(word -> word.length() > 1)
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
    }
}
