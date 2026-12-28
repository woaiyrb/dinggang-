package cn.edu.hebtu.publicity.entity.vo;

import lombok.Builder;
import lombok.Data;

/**
 * 用户端首页统计卡片。
 */
@Data
@Builder
public class HomeStatVO {

    private String label;

    private String value;

    private Long trend;

    private String icon;

    private String color;

    private String bg;
}
