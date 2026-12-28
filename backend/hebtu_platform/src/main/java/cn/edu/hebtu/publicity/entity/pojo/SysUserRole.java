package cn.edu.hebtu.publicity.entity.pojo;

import java.time.LocalDateTime;
import lombok.Data;

/**
 * 用户角色关联实体。
 */
@Data
public class SysUserRole {

    private Long id;

    private Long userId;

    private Long roleId;

    private LocalDateTime gmtCreate;
}
