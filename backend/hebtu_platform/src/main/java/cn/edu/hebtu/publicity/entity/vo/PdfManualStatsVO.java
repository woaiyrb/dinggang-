package cn.edu.hebtu.publicity.entity.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class PdfManualStatsVO {

    private Long totalCount;

    private Long publishedCount;

    private Long draftCount;

    private Long totalFileSize;
}
