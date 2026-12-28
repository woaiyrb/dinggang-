package cn.edu.hebtu.publicity.entity.dto;

import lombok.Data;

/** Teacher-managed account fields; role and region are always decided by the server. */
@Data
public class TeacherStudentRequest {
    private String username;
    private String password;
    private String nickname;
    private String phone;
    private Long teamId;
    private Integer status;
}
