package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

@Data
public class PdfManualRequest {

    @JsonAlias("manual_name")
    private String manualName;

    @JsonAlias("file_url")
    private String fileUrl;

    @JsonAlias("cover_url")
    private String coverUrl;

    @JsonAlias("team_id")
    private Long teamId;

    @JsonAlias("article_id")
    private Long articleId;

    @JsonAlias({"sort_order", "sortNo", "sort_no"})
    private Integer sortOrder;

    private Integer status;

    @JsonAlias({"reject_reason", "rejectReason", "audit_comment"})
    private String rejectReason;
}
