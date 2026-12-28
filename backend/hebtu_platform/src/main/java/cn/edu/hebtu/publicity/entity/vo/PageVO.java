package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

/**
 * 通用分页返回对象。
 *
 * 不对应数据库表，用于统一分页接口响应结构。
 */
@Data
public class PageVO<T> {

    private List<T> items;

    @JsonProperty("page_no")
    private Integer pageNo;

    @JsonProperty("page_size")
    private Integer pageSize;

    private Long total;

    public PageVO(List<T> items, Integer pageNo, Integer pageSize, Long total) {
        this.items = items;
        this.pageNo = pageNo;
        this.pageSize = pageSize;
        this.total = total;
    }
}
