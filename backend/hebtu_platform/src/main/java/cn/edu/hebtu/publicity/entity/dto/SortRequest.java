package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import lombok.Data;

@Data
public class SortRequest {

    private List<Item> items;

    @Data
    public static class Item {

        private Long id;

        @JsonProperty("sort_no")
        private Integer sortNo;
    }
}
