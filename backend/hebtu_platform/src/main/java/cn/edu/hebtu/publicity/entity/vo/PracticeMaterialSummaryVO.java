package cn.edu.hebtu.publicity.entity.vo;

import lombok.Data;

@Data
public class PracticeMaterialSummaryVO {
    private Long pendingCount;
    private Long adoptedCount;
    private Long rejectedCount;
    private Long totalCount;
}
