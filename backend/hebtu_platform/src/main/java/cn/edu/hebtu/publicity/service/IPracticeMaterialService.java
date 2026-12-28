package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialDecisionRequest;
import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialSummaryVO;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import java.util.List;

public interface IPracticeMaterialService {
    List<TeamVO> listTeams();
    PracticeMaterialVO submit(PracticeMaterialRequest request);
    PageVO<PracticeMaterialVO> listMine(Integer pageNo, Integer pageSize, String kind, String status);
    PracticeMaterialVO getMine(Long id);
    PageVO<PracticeMaterialVO> listAdmin(Integer pageNo, Integer pageSize, String kind, String status,
        Long teamId, String keyword);
    PracticeMaterialVO getAdmin(Long id);
    PracticeMaterialSummaryVO summarize(String kind, Long teamId, String keyword);
    PracticeMaterialVO decide(Long id, PracticeMaterialDecisionRequest request);
}
