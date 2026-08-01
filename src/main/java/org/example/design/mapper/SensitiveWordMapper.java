package org.example.design.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.example.design.entity.SensitiveWord;
import java.util.List;

/**
 * 敏感词 Mapper
 */
@Mapper
public interface SensitiveWordMapper {

    List<SensitiveWord> findAllEnabled();

    List<SensitiveWord> findAll();

    void insertWord(SensitiveWord word);

    void deleteById(Long id);

    void updateEnabled(Long id, Integer enabled);
}
