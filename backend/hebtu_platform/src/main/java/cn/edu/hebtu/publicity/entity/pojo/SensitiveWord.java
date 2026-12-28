package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

/**
 * 敏感词库实体。
 */
@Data
public class SensitiveWord {

    private Long id;

    private String word;

    private String replacement;

    private Integer status;
}
