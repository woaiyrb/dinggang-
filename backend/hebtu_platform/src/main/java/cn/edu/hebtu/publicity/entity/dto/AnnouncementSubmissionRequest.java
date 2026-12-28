package cn.edu.hebtu.publicity.entity.dto;

import lombok.Data;

/** Only content and the idempotency key are accepted; identity is resolved server-side. */
@Data
public class AnnouncementSubmissionRequest {
    private String title;
    private String content;
    private String submissionKey;
}
