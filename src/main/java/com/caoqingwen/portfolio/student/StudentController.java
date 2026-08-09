package com.caoqingwen.portfolio.student;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StudentController {
    private final JdbcTemplate jdbcTemplate;

    public StudentController(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/dashboard")
    public DashboardSummary dashboard() {
        long students = count("SELECT COUNT(*) FROM students");
        long activeStudents = count("SELECT COUNT(*) FROM students WHERE status = '在读'");
        long courses = count("SELECT COUNT(*) FROM courses");
        long enrollments = count("SELECT COUNT(*) FROM enrollments WHERE status = '已选课'");
        return new DashboardSummary(students, activeStudents, courses, enrollments);
    }

    @GetMapping("/students")
    public List<StudentView> students(@RequestParam(required = false, defaultValue = "") String keyword) {
        String pattern = "%" + keyword.trim() + "%";
        return jdbcTemplate.query("""
                SELECT id, student_no, name, gender, major, grade, phone, status, created_at, updated_at
                FROM students
                WHERE student_no LIKE ? OR name LIKE ? OR major LIKE ?
                ORDER BY student_no ASC
                """, (rs, rowNum) -> new StudentView(
                rs.getLong("id"),
                rs.getString("student_no"),
                rs.getString("name"),
                rs.getString("gender"),
                rs.getString("major"),
                rs.getString("grade"),
                rs.getString("phone"),
                rs.getString("status"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                rs.getTimestamp("updated_at").toLocalDateTime()
        ), pattern, pattern, pattern);
    }

    @PostMapping("/students")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResult createStudent(@Valid @RequestBody StudentRequest request) {
        try {
            jdbcTemplate.update("""
                    INSERT INTO students (student_no, name, gender, major, grade, phone, status)
                    VALUES (?, ?, ?, ?, ?, ?, ?)
                    """, request.studentNo(), request.name(), request.gender(), request.major(),
                    request.grade(), request.phone(), request.status());
        } catch (DuplicateKeyException exception) {
            throw new BusinessException("学号已经存在");
        }
        return new StudentResult("学生信息新增成功");
    }

    @PutMapping("/students/{id}")
    public StudentResult updateStudent(@PathVariable Long id, @Valid @RequestBody StudentRequest request) {
        int updated = jdbcTemplate.update("""
                UPDATE students
                SET student_no = ?, name = ?, gender = ?, major = ?, grade = ?, phone = ?, status = ?
                WHERE id = ?
                """, request.studentNo(), request.name(), request.gender(), request.major(),
                request.grade(), request.phone(), request.status(), id);
        if (updated == 0) {
            throw new BusinessException("学生记录不存在");
        }
        return new StudentResult("学生信息修改成功");
    }

    @DeleteMapping("/students/{id}")
    @Transactional
    public StudentResult deleteStudent(@PathVariable Long id) {
        Long enrollmentCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM enrollments WHERE student_id = ?", Long.class, id);
        if (enrollmentCount != null && enrollmentCount > 0) {
            throw new BusinessException("该学生存在选课记录，请先处理选课关系");
        }
        int deleted = jdbcTemplate.update("DELETE FROM students WHERE id = ?", id);
        if (deleted == 0) {
            throw new BusinessException("学生记录不存在");
        }
        return new StudentResult("学生信息删除成功");
    }

    @GetMapping("/courses")
    public List<CourseView> courses() {
        return jdbcTemplate.query("""
                SELECT c.id, c.course_code, c.name, c.teacher, c.credit, c.capacity,
                       c.schedule, COUNT(e.id) AS enrolled_count
                FROM courses c
                LEFT JOIN enrollments e ON e.course_id = c.id AND e.status = '已选课'
                GROUP BY c.id, c.course_code, c.name, c.teacher, c.credit, c.capacity, c.schedule
                ORDER BY c.course_code
                """, (rs, rowNum) -> new CourseView(
                rs.getLong("id"),
                rs.getString("course_code"),
                rs.getString("name"),
                rs.getString("teacher"),
                rs.getBigDecimal("credit"),
                rs.getInt("capacity"),
                rs.getInt("enrolled_count"),
                rs.getString("schedule")
        ));
    }

    @GetMapping("/enrollments")
    public List<EnrollmentView> enrollments() {
        return jdbcTemplate.query("""
                SELECT e.id, s.student_no, s.name AS student_name, c.course_code,
                       c.name AS course_name, e.score, e.status
                FROM enrollments e
                JOIN students s ON s.id = e.student_id
                JOIN courses c ON c.id = e.course_id
                ORDER BY s.student_no, c.course_code
                """, (rs, rowNum) -> new EnrollmentView(
                rs.getLong("id"),
                rs.getString("student_no"),
                rs.getString("student_name"),
                rs.getString("course_code"),
                rs.getString("course_name"),
                rs.getBigDecimal("score"),
                rs.getString("status")
        ));
    }

    @PostMapping("/enrollments")
    @ResponseStatus(HttpStatus.CREATED)
    public StudentResult enroll(@Valid @RequestBody EnrollmentRequest request) {
        Integer studentExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM students WHERE id = ?", Integer.class, request.studentId());
        if (studentExists == null || studentExists == 0) {
            throw new BusinessException("学生不存在");
        }
        Integer capacity = jdbcTemplate.queryForObject(
                "SELECT capacity FROM courses WHERE id = ?", Integer.class, request.courseId());
        Integer enrolled = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM enrollments WHERE course_id = ? AND status = '已选课'",
                Integer.class, request.courseId());
        if (capacity == null) {
            throw new BusinessException("课程不存在");
        }
        if (enrolled != null && enrolled >= capacity) {
            throw new BusinessException("课程人数已满");
        }
        try {
            jdbcTemplate.update("""
                    INSERT INTO enrollments (student_id, course_id, status)
                    VALUES (?, ?, '已选课')
                    """, request.studentId(), request.courseId());
        } catch (DuplicateKeyException exception) {
            throw new BusinessException("该学生已经选过这门课程");
        }
        return new StudentResult("选课成功");
    }

    @PutMapping("/enrollments/{id}/score")
    public StudentResult updateScore(@PathVariable Long id, @Valid @RequestBody ScoreRequest request) {
        int updated = jdbcTemplate.update(
                "UPDATE enrollments SET score = ? WHERE id = ?", request.score(), id);
        if (updated == 0) {
            throw new BusinessException("选课记录不存在");
        }
        return new StudentResult("成绩保存成功");
    }

    private long count(String sql) {
        Long value = jdbcTemplate.queryForObject(sql, Long.class);
        return value == null ? 0 : value;
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> businessError(BusinessException exception) {
        return Map.of("message", exception.getMessage());
    }

    public record DashboardSummary(long studentCount, long activeStudentCount, long courseCount, long enrollmentCount) {
    }

    public record StudentView(Long id, String studentNo, String name, String gender, String major, String grade,
                              String phone, String status, LocalDateTime createdAt, LocalDateTime updatedAt) {
    }

    public record StudentRequest(
            @NotBlank String studentNo,
            @NotBlank String name,
            @NotBlank String gender,
            @NotBlank String major,
            @NotBlank String grade,
            @NotBlank String phone,
            @NotBlank String status
    ) {
    }

    public record StudentResult(String message) {
    }

    public record CourseView(Long id, String courseCode, String name, String teacher, BigDecimal credit,
                             int capacity, int enrolledCount, String schedule) {
    }

    public record EnrollmentView(Long id, String studentNo, String studentName, String courseCode,
                                 String courseName, BigDecimal score, String status) {
    }

    public record EnrollmentRequest(@NotNull Long studentId, @NotNull Long courseId) {
    }

    public record ScoreRequest(@NotNull @DecimalMin("0.0") @DecimalMax("100.0") BigDecimal score) {
    }

    private static class BusinessException extends RuntimeException {
        private BusinessException(String message) {
            super(message);
        }
    }
}
