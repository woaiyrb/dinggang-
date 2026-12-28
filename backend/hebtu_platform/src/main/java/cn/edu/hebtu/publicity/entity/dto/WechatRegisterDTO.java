package cn.edu.hebtu.publicity.entity.dto;

import lombok.Data;

@Data
public class WechatRegisterDTO {

    private String code;

    private String username;

    private String password;

    private String nickname;

    private Long teamId;

    private String phone;
}
