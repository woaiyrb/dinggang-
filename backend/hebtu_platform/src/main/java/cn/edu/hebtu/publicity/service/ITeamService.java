package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.InstructorRequest;
import cn.edu.hebtu.publicity.entity.dto.TeamRequest;
import cn.edu.hebtu.publicity.entity.vo.FileUploadResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamImageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;

/**
 * 分队管理服务。
 */
public interface ITeamService {

    /**
     * 分页查询分队。
     *
     * @param pageNo 页码
     * @param pageSize 每页数量
     * @param keyword 搜索关键字
     * @return 分队分页
     */
    PageVO<TeamVO> pageTeams(Integer pageNo, Integer pageSize, String keyword);

    /**
     * 查询分队详情。
     *
     * @param teamId 分队 ID
     * @return 分队详情
     */
    TeamVO getTeam(Long teamId);

    TeamVO getPublicTeam(Long teamId);

    /**
     * 查询启用分队选项。
     *
     * @return 分队列表
     */
    List<TeamVO> listTeamOptions();

    /**
     * 创建分队。
     *
     * @param request 分队请求
     * @return 分队 ID
     */
    Long createTeam(TeamRequest request);

    /**
     * 修改分队。
     *
     * @param teamId 分队 ID
     * @param request 分队请求
     */
    void updateTeam(Long teamId, TeamRequest request);

    /**
     * 删除分队。
     *
     * @param teamId 分队 ID
     */
    void deleteTeam(Long teamId);

    /**
     * 分配驻县教师。
     *
     * @param teamId 分队 ID
     * @param request 教师请求
     */
    void assignInstructor(Long teamId, InstructorRequest request);

    /**
     * 标记或取消优秀团队。
     *
     * @param teamId 分队 ID
     * @param request 优秀团队修改请求
     */
    void updateFeatured(Long teamId, cn.edu.hebtu.publicity.entity.dto.TeamFeaturedRequest request);

    /**
     * 查询分队成员。
     *
     * @param teamId 分队 ID
     * @param pageNo 页码
     * @param pageSize 每页数量
     * @return 成员分页
     */
    PageVO<UserVO> pageMembers(Long teamId, Integer pageNo, Integer pageSize, String keyword, String roleCode);

    PageVO<UserVO> pagePublicMembers(Long teamId, Integer pageNo, Integer pageSize, String keyword, String roleCode);

    List<TeamImageVO> listTeamImages(Long teamId);

    List<TeamImageVO> listPublicTeamImages(Long teamId);

    List<TeamImageVO> listMyTeamImages();

    TeamImageVO uploadMyTeamImage(MultipartFile file);

    void deleteMyTeamImage(Long imageId);

    boolean canManageTeamAvatar(Long teamId);

    boolean canManageMyTeamAvatar();

    FileUploadResponseVO uploadTeamAvatar(Long teamId, MultipartFile file);
}
