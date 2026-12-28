package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.RoleIdsRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.dto.UserProfileUpdateRequest;
import cn.edu.hebtu.publicity.entity.dto.UserRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;

/**
 * 用户管理服务。
 */
public interface IUserService {

    /**
     * 分页查询用户。
     *
     * @param pageNo 页码
     * @param pageSize 每页数量
     * @param keyword 搜索关键字
     * @param teamId 分队筛选
     * @param roleCode 角色编码筛选
     * @return 用户分页
     */
    PageVO<UserVO> pageUsers(
        Integer pageNo,
        Integer pageSize,
        String keyword,
        Long teamId,
        String roleCode,
        Integer status
    );

    /**
     * 查询用户详情。
     *
     * @param userId 用户 ID
     * @return 用户详情
     */
    UserVO getUser(Long userId);

    UserVO getCurrentProfile();

    UserVO getPublicProfile(Long userId);

    void updateCurrentProfile(UserProfileUpdateRequest request);

    /**
     * 修改当前用户头像。
     *
     * @param avatarUrl 头像访问地址
     */
    void updateCurrentAvatar(String avatarUrl);

    /**
     * 创建用户。
     *
     * @param request 用户请求
     * @return 新用户 ID
     */
    Long createUser(UserRequest request);

    /**
     * 修改用户。
     *
     * @param userId 用户 ID
     * @param request 用户请求
     */
    void updateUser(Long userId, UserRequest request);

    /**
     * 修改用户状态。
     *
     * @param userId 用户 ID
     * @param request 状态请求
     */
    void updateStatus(Long userId, StatusRequest request);

    /**
     * 绑定用户角色。
     *
     * @param userId 用户 ID
     * @param request 角色 ID 请求
     */
    void bindRoles(Long userId, RoleIdsRequest request);
}
