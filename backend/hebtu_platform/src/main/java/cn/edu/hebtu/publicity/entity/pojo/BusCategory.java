package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

/**
 * 分类表实体。
 */
@Data
public class BusCategory {

    private Long id;

    private String categoryCode;

    private String categoryName;

    private String description;

    private String writingTip;

    private String exampleUrl;

    private Integer sortNo;

    private Integer status;
}
