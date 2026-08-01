package org.example.design.security;

import org.example.design.entity.SensitiveWord;
import org.example.design.mapper.SensitiveWordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 敏感词过滤引擎
 * 基于 DFA（确定有限自动机）算法实现高性能敏感词匹配与替换
 */
@Component
public class SensitiveWordFilter {

    private static final Logger logger = LoggerFactory.getLogger(SensitiveWordFilter.class);

    @Autowired
    private SensitiveWordMapper sensitiveWordMapper;

    // DFA 树结构：每个节点的子节点映射
    // ConcurrentHashMap 不允许 null，用 SENTINEL 标记词尾
    private static final Object SENTINEL = new Object();
    private final Map<Object, Object> dfaTree = new ConcurrentHashMap<>();

    // 敏感词是否已加载
    private volatile boolean initialized = false;

    /**
     * 初始化：从数据库加载敏感词并构建 DFA 树
     */
    @PostConstruct
    public void init() {
        reloadSensitiveWords();
    }

    /**
     * 重新加载敏感词库（支持热更新）
     */
    public void reloadSensitiveWords() {
        try {
            List<SensitiveWord> words = sensitiveWordMapper.findAllEnabled();
            dfaTree.clear();

            for (SensitiveWord sw : words) {
                addWordToTree(sw.getWord());
            }

            initialized = true;
            logger.info("敏感词库加载完成，共 {} 个敏感词", words.size());
        } catch (Exception e) {
            logger.error("加载敏感词库失败: {}", e.getMessage());
            // 数据库不可用时使用内置兜底词库
            loadFallbackWords();
        }
    }

    /**
     * 兜底内置敏感词库（数据库不可用时使用）
     */
    private void loadFallbackWords() {
        String[] fallback = {"代考", "代课", "作弊", "枪手", "替考", "赌博", "色情", "毒品",
                "暴力", "诈骗", "传销", "考试答案", "四六级答案", "论文代写"};
        for (String word : fallback) {
            addWordToTree(word);
        }
        initialized = true;
        logger.info("已加载内置兜底敏感词库，共 {} 个", fallback.length);
    }

    /**
     * 将敏感词添加到 DFA 树
     */
    @SuppressWarnings("unchecked")
    private void addWordToTree(String word) {
        if (word == null || word.isEmpty()) return;

        Map<Object, Object> currentMap = dfaTree;
        for (int i = 0; i < word.length(); i++) {
            char c = word.charAt(i);
            Object sub = currentMap.get(c);
            Map<Object, Object> subMap;

            if (sub == null) {
                subMap = new ConcurrentHashMap<>();
                currentMap.put(c, subMap);
            } else {
                subMap = (Map<Object, Object>) sub;
            }

            currentMap = subMap;

            // 标记词尾（使用 SENTINEL 而非 null）
            if (i == word.length() - 1) {
                currentMap.put("isEnd", SENTINEL);
            }
        }
    }

    /**
     * 过滤文本中的敏感词，替换为 ***
     *
     * @param text 原始文本
     * @return 过滤后的文本
     */
    public String filter(String text) {
        if (text == null || text.isEmpty() || !initialized) {
            return text;
        }

        StringBuilder result = new StringBuilder(text);
        boolean found = false;

        for (int i = 0; i < result.length(); i++) {
            int matchLen = checkSensitiveWord(result.toString(), i);
            if (matchLen > 0) {
                String matched = result.substring(i, i + matchLen);
                // 替换为等长的 *
                String replacement = "*".repeat(matchLen);
                result.replace(i, i + matchLen, replacement);
                found = true;
                logger.warn("[敏感词过滤] 命中敏感词: \"{}\" → \"{}\"", matched, replacement);
                i += matchLen - 1; // 跳过已替换部分
            }
        }

        return result.toString();
    }

    /**
     * 检查从指定位置开始是否匹配敏感词
     *
     * @return 匹配到的敏感词长度，0表示未匹配
     */
    @SuppressWarnings("unchecked")
    private int checkSensitiveWord(String text, int beginIndex) {
        Map<Object, Object> currentMap = dfaTree;
        int matchLength = 0;
        boolean isEnd = false;

        for (int i = beginIndex; i < text.length(); i++) {
            char c = text.charAt(i);
            Object sub = currentMap.get(c);

            if (sub == null) {
                break; // 不匹配，退出
            }

            currentMap = (Map<Object, Object>) sub;
            matchLength++;

            // 检查是否到达词尾
            if (currentMap.containsKey("isEnd")) {
                isEnd = true;
                // 继续匹配更长的词（贪心策略）
            }
        }

        return isEnd ? matchLength : 0;
    }

    /**
     * 检测文本是否包含敏感词
     */
    public boolean containsSensitiveWord(String text) {
        if (text == null || text.isEmpty() || !initialized) {
            return false;
        }

        for (int i = 0; i < text.length(); i++) {
            if (checkSensitiveWord(text, i) > 0) {
                return true;
            }
        }
        return false;
    }

    /**
     * 提取文本中的所有敏感词
     */
    public List<String> extractSensitiveWords(String text) {
        List<String> found = new ArrayList<>();
        if (text == null || text.isEmpty() || !initialized) {
            return found;
        }

        for (int i = 0; i < text.length(); i++) {
            int len = checkSensitiveWord(text, i);
            if (len > 0) {
                found.add(text.substring(i, i + len));
                i += len - 1;
            }
        }
        return found;
    }
}
