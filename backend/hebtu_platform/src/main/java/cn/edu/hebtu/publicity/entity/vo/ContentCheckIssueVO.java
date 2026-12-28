package cn.edu.hebtu.publicity.entity.vo;

import cn.edu.hebtu.publicity.entity.enums.CheckType;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 内容检查问题。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ContentCheckIssueVO {

    private CheckType type;

    private String message;

    private Long ruleId;

    private String rule;

    private String text;

    private String suggestion;

    private Integer startIndex;

    private Integer endIndex;

    public ContentCheckIssueVO(CheckType type, String message, String text, Integer startIndex, Integer endIndex) {
        this.type = type;
        this.message = message;
        this.text = text;
        this.startIndex = startIndex;
        this.endIndex = endIndex;
    }
}
