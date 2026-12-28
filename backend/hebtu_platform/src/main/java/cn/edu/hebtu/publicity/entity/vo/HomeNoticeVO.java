package cn.edu.hebtu.publicity.entity.vo;

import lombok.Data;

/**
 * 用户端首页公告条目。
 */
@Data
public class HomeNoticeVO {

    private Long id;

    private String title;

    private String date;

    private String content;

    private String bizType;

    private Long bizId;
}
