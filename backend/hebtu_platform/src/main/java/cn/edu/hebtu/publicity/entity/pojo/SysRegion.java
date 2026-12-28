package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

/**
 * 区域字典实体。
 */
@Data
public class SysRegion {

    private Long id;

    private String regionCode;

    private String regionName;

    private Integer sortNo;

    private Integer status;
}
