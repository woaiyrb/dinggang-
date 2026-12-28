package cn.edu.hebtu.publicity.entity.dto;

import java.util.List;
import lombok.Data;

/**
 * HTML sync payload pushed by Xiumi.
 */
@Data
public class XiumiArticleSyncRequest {

    private List<XiumiArticleItemRequest> articles;
}
