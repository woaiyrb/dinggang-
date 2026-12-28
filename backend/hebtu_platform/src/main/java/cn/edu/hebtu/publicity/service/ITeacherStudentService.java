package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.StudentPasswordRequest;
import cn.edu.hebtu.publicity.entity.dto.TeacherStudentRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import java.util.List;

public interface ITeacherStudentService {
    List<TeamVO> listTeams();
    PageVO<UserVO> listStudents(Integer pageNo, Integer pageSize, String keyword, Long teamId, Integer status);
    UserVO getStudent(Long studentId);
    Long createStudent(TeacherStudentRequest request);
    void updateStudent(Long studentId, TeacherStudentRequest request);
    void updateStatus(Long studentId, StatusRequest request);
    void resetPassword(Long studentId, StudentPasswordRequest request);
}
