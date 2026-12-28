package cn.edu.hebtu.publicity.controller.user;

import cn.edu.hebtu.publicity.entity.dto.StudentPasswordRequest;
import cn.edu.hebtu.publicity.entity.dto.TeacherStudentRequest;
import cn.edu.hebtu.publicity.entity.dto.StatusRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.result.Result;
import cn.edu.hebtu.publicity.service.ITeacherStudentService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/user/teacher")
@RequiredArgsConstructor
public class TeacherStudentController {
    private final ITeacherStudentService studentService;

    @GetMapping("/teams")
    public Result<List<TeamVO>> teams() {
        return Result.success(studentService.listTeams());
    }

    @GetMapping("/students")
    public Result<PageVO<UserVO>> students(@RequestParam(value = "page_no", required = false) Integer pageNo,
            @RequestParam(value = "page_size", required = false) Integer pageSize,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "team_id", required = false) Long teamId,
            @RequestParam(value = "status", required = false) Integer status) {
        return Result.success(studentService.listStudents(pageNo, pageSize, keyword, teamId, status));
    }

    @PostMapping("/students")
    public Result<IdResponseVO> create(@RequestBody TeacherStudentRequest request) {
        return Result.success(new IdResponseVO(studentService.createStudent(request)));
    }

    @GetMapping("/students/{id}")
    public Result<UserVO> detail(@PathVariable("id") Long id) {
        return Result.success(studentService.getStudent(id));
    }

    @PatchMapping("/students/{id}")
    public Result<Void> update(@PathVariable("id") Long id, @RequestBody TeacherStudentRequest request) {
        studentService.updateStudent(id, request);
        return Result.success();
    }

    @PostMapping("/students/{id}/update")
    public Result<Void> updateViaPost(@PathVariable("id") Long id, @RequestBody TeacherStudentRequest request) {
        return update(id, request);
    }

    @PatchMapping("/students/{id}/status")
    public Result<Void> status(@PathVariable("id") Long id, @RequestBody StatusRequest request) {
        studentService.updateStatus(id, request);
        return Result.success();
    }

    @PostMapping("/students/{id}/status/update")
    public Result<Void> statusViaPost(@PathVariable("id") Long id, @RequestBody StatusRequest request) {
        return status(id, request);
    }

    @PutMapping("/students/{id}/password")
    public Result<Void> password(@PathVariable("id") Long id, @RequestBody StudentPasswordRequest request) {
        studentService.resetPassword(id, request);
        return Result.success();
    }

    @PostMapping("/students/{id}/password/update")
    public Result<Void> passwordViaPost(@PathVariable("id") Long id, @RequestBody StudentPasswordRequest request) {
        return password(id, request);
    }
}
