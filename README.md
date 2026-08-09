# 学生信息管理系统

这是一个可运行的学生信息管理全栈项目，覆盖学生档案、课程安排、选课关系和成绩录入。项目使用 MySQL 保存真实业务数据，前端页面由 Spring Boot 提供。

## 技术栈

- 后端：Java 17、Spring Boot 3、Spring JDBC、Maven
- 前端：HTML、CSS、JavaScript、Fetch API
- 数据库：MySQL 8、UTF-8

## 启动

先创建数据库：

```sql
CREATE DATABASE student_information_system
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_0900_ai_ci;
```

配置本地 MySQL 环境变量后启动：

```powershell
cd E:\chatgptxiangmu\projects\student-information-system
$env:MYSQL_HOST = "127.0.0.1"
$env:MYSQL_PORT = "3307"
$env:MYSQL_DATABASE = "student_information_system"
$env:MYSQL_USERNAME = "root"
$env:MYSQL_PASSWORD = "你的本地 MySQL 密码"
$env:SERVER_PORT = "8083"
mvn spring-boot:run
```

访问 `http://localhost:8083`。应用启动时会自动执行 `schema.sql` 和 `data.sql`，用于创建表结构和写入演示数据。

## 数据库设计

```text
students 1 ---- n enrollments n ---- 1 courses
```

- `students`：学生基本信息和学籍状态。
- `courses`：课程编号、教师、学分、容量和上课安排。
- `enrollments`：学生与课程的关系、成绩和状态。

`enrollments` 使用 `(student_id, course_id)` 唯一索引，防止重复选课；外键保证关系记录指向有效的学生和课程。

## 核心接口

| 方法 | 路径 | 用途 |
| --- | --- | --- |
| GET | `/api/health` | 健康检查 |
| GET | `/api/dashboard` | 首页统计 |
| GET | `/api/students?keyword=` | 查询学生 |
| POST | `/api/students` | 新增学生 |
| PUT | `/api/students/{id}` | 修改学生 |
| DELETE | `/api/students/{id}` | 删除无选课学生 |
| GET | `/api/courses` | 查询课程及人数 |
| GET | `/api/enrollments` | 查询选课成绩 |
| POST | `/api/enrollments` | 新增选课 |
| PUT | `/api/enrollments/{id}/score` | 录入 0 到 100 分 |

## 已实现规则

1. 学号唯一，重复学号返回业务提示。
2. 选课前校验学生、课程和容量。
3. 唯一索引拦截重复选课。
4. 有选课记录的学生不能直接删除。
5. 成绩限制在 `0–100`。

## 当前验证

Spring Boot 测试通过；MySQL 连接正常，当前数据库包含 4 名学生、4 门课程、6 条选课记录。新增学生、重复学号拦截、选课、重复选课拦截、删除保护和成绩录入均已回归验证。

## 面试边界

当前版本重点展示单体 Spring Boot、REST API、关系型数据库设计、唯一约束、外键和前后端联调。登录权限、分页、导出和统计图表属于后续迭代，不应描述为当前已完成。