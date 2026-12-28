package cn.edu.hebtu.publicity.entity.dto;

import lombok.Data;

/**
 * 前台发表评论请求体。
 */
@Data
public class CommentCreateRequest {

    /**
     * 评论内容。
     */
    private String content;
}
