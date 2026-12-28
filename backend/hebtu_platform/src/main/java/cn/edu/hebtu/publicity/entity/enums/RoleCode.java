package cn.edu.hebtu.publicity.entity.enums;

import java.util.Arrays;
import lombok.Getter;

/**
 * System role codes.
 */
@Getter
public enum RoleCode {

    ADMIN("ADMIN", "Admin"),
    SYSTEM_ADMIN("SYSTEM_ADMIN", "System Admin"),
    PROPAGANDA_ADMIN("PROPAGANDA_ADMIN", "Propaganda Admin"),
    DEPARTMENT_ADMIN("DEPARTMENT_ADMIN", "Department Admin"),
    STUDENT_ADMIN("STUDENT_ADMIN", "Student Admin"),
    TEACHER("TEACHER", "Teacher"),
    INSTRUCTOR("INSTRUCTOR", "Instructor"),
    STUDENT("STUDENT", "Student"),
    INTERN("INTERN", "Intern"),
    STUDENT_CAPTAIN("STUDENT_CAPTAIN", "Student Captain"),
    REGION_DIRECTOR("REGION_DIRECTOR", "Region Director");

    private final String code;

    private final String name;

    RoleCode(String code, String name) {
        this.code = code;
        this.name = name;
    }

    public static boolean isAdmin(String roleCode) {
        return ADMIN.code.equals(roleCode)
            || SYSTEM_ADMIN.code.equals(roleCode)
            || PROPAGANDA_ADMIN.code.equals(roleCode)
            || DEPARTMENT_ADMIN.code.equals(roleCode)
            || STUDENT_ADMIN.code.equals(roleCode);
    }

    public static boolean isTeacher(String roleCode) {
        return TEACHER.code.equals(roleCode)
            || INSTRUCTOR.code.equals(roleCode);
    }

    public static boolean isStudent(String roleCode) {
        return STUDENT.code.equals(roleCode)
            || INTERN.code.equals(roleCode)
            || STUDENT_CAPTAIN.code.equals(roleCode);
    }

    public static boolean exists(String roleCode) {
        return Arrays.stream(values()).anyMatch(role -> role.code.equals(roleCode));
    }
}
