package cn.edu.hebtu.publicity.entity.enums;

/**
 * 投稿稿件状态。
 */
public enum ArticleStatus {

    DRAFT(0),
    AI_REVIEWING(10),
    TEAM_PROMOTER_REVIEWING(1),
    PENDING_REVIEW(1),
    TEACHER_REVIEWING(2),
    ADMIN_REVIEWING(2),
    CENTER_PROMOTER_REVIEWING(3),
    NEWS_LEADER_REVIEWING(4),
    CENTER_LEADER_REVIEWING(5),
    APPROVED(6),
    PUBLISHED(7),
    RETURNED(8),
    REJECTED(9);

    private final int code;

    ArticleStatus(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }

    public boolean isEditable() {
        return this == DRAFT || this == REJECTED || this == RETURNED;
    }

    public static boolean isManualReviewing(Integer code) {
        return code != null && code >= TEAM_PROMOTER_REVIEWING.code && code <= CENTER_LEADER_REVIEWING.code;
    }

    public static String statusText(Integer code) {
        if (code == null) {
            return "未知状态";
        }
        return switch (code) {
            case 0 -> "待修改";
            case 1 -> "分队宣传员审核中";
            case 2 -> "驻县教师审核中";
            case 3 -> "中心宣传员审核中";
            case 4 -> "新闻宣传负责人审核中";
            case 5 -> "中心负责人审核中";
            case 6 -> "审核通过";
            case 7 -> "已发布";
            case 8 -> "已退回";
            case 9 -> "已驳回";
            case 10 -> "内容检测中";
            default -> "未知状态";
        };
    }

    public static ArticleStatus of(Integer code) {
        if (code == null) {
            return null;
        }
        for (ArticleStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        return null;
    }
}
