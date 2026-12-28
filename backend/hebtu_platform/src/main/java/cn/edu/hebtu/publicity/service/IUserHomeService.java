package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.UserHomeVO;

public interface IUserHomeService {

    UserHomeVO getHome(Long currentUserId, String period);
}
