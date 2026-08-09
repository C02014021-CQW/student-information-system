INSERT INTO students (id, student_no, name, gender, major, grade, phone, status)
VALUES
  (1, '20240101', '曹庆雯', '女', '计算机科学与技术', '2024级', '13800000000', '在读'),
  (2, '20240102', '李晨', '男', '软件工程', '2024级', '13900000000', '在读'),
  (3, '20230108', '王雨桐', '女', '信息安全', '2023级', '13700000000', '在读'),
  (4, '20220115', '陈思远', '男', '数据科学与大数据技术', '2022级', '13600000000', '毕业')
ON DUPLICATE KEY UPDATE
  name = VALUES(name), gender = VALUES(gender), major = VALUES(major),
  grade = VALUES(grade), phone = VALUES(phone), status = VALUES(status);

INSERT INTO courses (id, course_code, name, teacher, credit, capacity, schedule)
VALUES
  (1, 'CS301', '数据库原理', '周老师', 3.0, 60, '周二 3-4节 / 教学楼A201'),
  (2, 'CS305', 'Java程序设计', '刘老师', 3.0, 50, '周三 1-2节 / 教学楼B302'),
  (3, 'CS307', '软件测试基础', '孙老师', 2.0, 45, '周四 5-6节 / 教学楼C105'),
  (4, 'CS401', '人工智能导论', '赵老师', 2.5, 40, '周五 3-4节 / 实验楼201')
ON DUPLICATE KEY UPDATE
  name = VALUES(name), teacher = VALUES(teacher), credit = VALUES(credit),
  capacity = VALUES(capacity), schedule = VALUES(schedule);

INSERT IGNORE INTO enrollments (student_id, course_id, score, status)
VALUES
  (1, 1, 92.0, '已选课'),
  (1, 2, 88.0, '已选课'),
  (2, 1, 86.0, '已选课'),
  (2, 3, 79.0, '已选课'),
  (3, 1, 90.0, '已选课'),
  (3, 4, 94.0, '已选课');
