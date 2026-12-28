package com.campus.notice.service.impl;

import cn.hutool.dfa.WordTree;
import com.campus.notice.service.ISensitiveWordService;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 校园违规/敏感词 DFA 状态机过滤实现
 */
@Slf4j
@Service
public class SensitiveWordServiceImpl implements ISensitiveWordService {

    private final WordTree wordTree = new WordTree();

    @PostConstruct
    public void init() {
        reloadDictionary();
    }

    @Override
    public boolean containsSensitiveWord(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        return wordTree.isMatch(text);
    }

    @Override
    public List<String> findSensitiveWords(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return wordTree.matchAll(text, -1, false, false);
    }

    @Override
    public String filter(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        List<String> matchWords = findSensitiveWords(text);
        String result = text;
        for (String word : matchWords) {
            result = result.replace(word, "*".repeat(word.length()));
        }
        return result;
    }

    @Override
    public synchronized void reloadDictionary() {
        try {
            wordTree.clear();
            ClassPathResource resource = new ClassPathResource("sensitive_words.txt");
            if (resource.exists()) {
                int count = 0;
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String word = line.trim();
                        if (!word.isEmpty() && !word.startsWith("#")) {
                            wordTree.addWord(word);
                            count++;
                        }
                    }
                }
                log.info("[安全模块] 校园敏感词字典加载成功，共加载违禁词条: {} 条", count);
            } else {
                log.warn("[安全模块] 未找到敏感词字典文件 sensitive_words.txt");
            }
        } catch (Exception e) {
            log.error("[安全模块] 加载敏感词字典异常: {}", e.getMessage(), e);
        }
    }
}
