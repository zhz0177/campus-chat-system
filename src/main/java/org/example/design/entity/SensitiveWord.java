package org.example.design.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.Date;

/**
 * 敏感词实体
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SensitiveWord {
    private Long id;
    private String word;
    private Integer level;    // 1-一般, 2-严重, 3-极严重
    private Integer enabled;  // 0-禁用, 1-启用
    private Date createdAt;
}
