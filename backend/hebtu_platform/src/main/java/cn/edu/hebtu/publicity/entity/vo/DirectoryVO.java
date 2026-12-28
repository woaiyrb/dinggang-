package cn.edu.hebtu.publicity.entity.vo;

import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.databind.annotation.JsonNaming;
import java.util.List;
import lombok.Builder;
import lombok.Data;

/**
 * 基础字典聚合返回对象。
 */
@Data
@Builder
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
public class DirectoryVO {

    private List<RoleVO> roles;

    private List<TeamVO> teams;

    private List<RegionVO> regions;

    private List<CategoryVO> categories;
}
