package com.campus.notice.service;

import java.util.List;

/**
 * 校园敏感词过滤服务 (DFA 算法)
 */
public interface ISensitiveWordService {

    /**
     * 检测文本是否包含敏感词
     * @param text 待测文本
     * @return true-包含敏感违禁词
     */
    boolean containsSensitiveWord(String text);

    /**
     * 查找文本中命中的所有敏感词列表
     * @param text 待测文本
     * @return 命中的敏感词集合
     */
    List<String> findSensitiveWords(String text);

    /**
     * 脱敏替换敏感词为指定掩码字符 (如 ***)
     * @param text 原文本
     * @return 脱敏后文本
     */
    String filter(String text);

    /**
     * 重新加载敏感词字典文件
     */
    void reloadDictionary();
}
