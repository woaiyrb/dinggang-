package cn.edu.hebtu.publicity.entity.dto;

import com.fasterxml.jackson.annotation.JsonAlias;
import lombok.Data;

@Data
public class BindTeamRequest {

    @JsonAlias("team_id")
    private Long teamId;
}
