package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 秀米编辑会话。
 */
@Data
public class XiumiSession {

    private Long id;

    private Long articleId;

    private Long userId;

    private String sessionKey;

    private String xiumiId;

    private String callbackPayload;

    private Integer status;

    private LocalDateTime gmtCreate;

    private LocalDateTime gmtModified;
}
