package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 内容检查结果。
 */
@Data
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class ContentCheckResult {

    private boolean passed = true;

    private String cleanedContent;

    private List<ContentCheckIssueVO> issues = new ArrayList<>();

    public void addIssue(ContentCheckIssueVO issue) {
        if (issue == null) {
            return;
        }
        issues.add(issue);
        passed = false;
    }
}
