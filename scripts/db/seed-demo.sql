-- Synthetic records for a local or dedicated demonstration database.
-- Negative fixture IDs leave Hibernate's application sequences untouched.
BEGIN;

INSERT INTO users (user_id, created_at, updated_at, provider, provider_id, role,
                   nickname, name, email, position, region, skill_level)
VALUES
    (-101, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'GITHUB', 'devmate-demo-leader', 'USER',
     '샘플리더', '데모 리더', 'leader@example.invalid', 'BACKEND', 'SEOUL', 'BEGINNER'),
    (-102, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'GITHUB', 'devmate-demo-member', 'USER',
     '샘플멤버', '데모 팀원', 'member@example.invalid', 'FRONTEND', 'SEOUL', 'BEGINNER'),
    (-103, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'GITHUB', 'devmate-demo-applicant', 'USER',
     '샘플지원자', '데모 지원자', 'applicant@example.invalid', 'FRONTEND', 'SEOUL', 'BEGINNER')
ON CONFLICT (user_id) DO NOTHING;

INSERT INTO project (project_id, created_at, updated_at, title, short_description,
                     project_status, collaborate_style, preferred_region, project_level,
                     start_date, end_date, recruit_size, current_size,
                     backend_members, current_backend, frontend_members, current_frontend,
                     design_members, current_design, pm_members, current_pm)
VALUES
    (-201, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '동네 책모임',
     '동네 독서 모임을 검색하고 신청하는 서비스를 만들 프론트엔드 팀원을 모집합니다.',
     'RECRUITING', 'HYBRID', 'SEOUL', 'BEGINNER',
     CURRENT_DATE + 7, CURRENT_DATE + 45, 2, 1, 1, 1, 1, 0, 0, 0, 0, 0),
    (-202, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '공공시설 지도',
     '지역 공공시설을 지도에서 검색하고 운영 시간을 보여주는 프로젝트입니다.',
     'IN_PROGRESS', 'HYBRID', 'SEOUL', 'BEGINNER',
     CURRENT_DATE - 7, CURRENT_DATE + 21, 2, 2, 1, 1, 1, 1, 0, 0, 0, 0),
    (-203, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '스터디 일정표',
     '스터디 일정과 자료를 공유하는 도구를 완성했습니다.',
     'COMPLETED', 'HYBRID', 'SEOUL', 'BEGINNER',
     CURRENT_DATE - 60, CURRENT_DATE - 10, 2, 2, 1, 1, 1, 1, 0, 0, 0, 0)
ON CONFLICT (project_id) DO NOTHING;

INSERT INTO membership (membership_id, created_at, updated_at, project_id, user_id,
                        membership_role, membership_status)
VALUES
    (-301, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -201, -101, 'LEADER', 'PARTICIPATION'),
    (-302, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, -101, 'LEADER', 'PARTICIPATION'),
    (-303, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, -102, 'MEMBER', 'PARTICIPATION'),
    (-304, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -203, -101, 'LEADER', 'PARTICIPATION'),
    (-305, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -203, -102, 'MEMBER', 'PARTICIPATION')
ON CONFLICT (membership_id) DO NOTHING;

INSERT INTO application (application_id, created_at, updated_at, project_id, user_id,
                         apply_position, application_status, content)
VALUES
    (-401, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -201, -103, 'FRONTEND', 'STANDBY',
     'Vue로 검색 결과와 모임 상세 화면을 구현하고 싶습니다.'),
    (-402, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, -102, 'FRONTEND', 'APPROVAL',
     '지도와 시설 목록을 연결하는 화면을 담당하겠습니다.')
ON CONFLICT (application_id) DO NOTHING;

INSERT INTO doc (doc_id, created_at, updated_at, project_id, name, method, path, parameter, response_example)
VALUES
    (-501, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '시설 목록 조회', 'GET', '/api/facilities',
     'district: 구 이름, page: 0부터 시작하는 페이지 번호',
     '{"items":[{"id":1,"name":"샘플 공공도서관"}],"totalCount":1}'),
    (-502, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '시설 상세 조회', 'GET', '/api/facilities/{id}',
     'id: 시설 ID',
     '{"id":1,"name":"샘플 공공도서관","openingHours":"09:00–18:00"}')
ON CONFLICT (doc_id) DO NOTHING;

INSERT INTO to_do_list (to_do_list_id, created_at, updated_at, project_id, title, position,
                        content, priority, start_date, end_date, done)
VALUES
    (-601, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '시설 목록 연결', 'FRONTEND',
     '시설 목록 API를 지도 화면에 연동하고 빈 검색 결과를 표시합니다.',
     'HIGH', CURRENT_DATE, CURRENT_DATE, false),
    (-602, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '운영 시간 응답 확인', 'BACKEND',
     '운영 시간이 비어 있는 데이터의 응답 형식을 확인했습니다.',
     'MEDIUM', CURRENT_DATE - 2, CURRENT_DATE - 1, true)
ON CONFLICT (to_do_list_id) DO NOTHING;

INSERT INTO review (review_id, project_id, user_id, star, content)
VALUES (-701, -203, -102, 5, '일정과 API 명세를 함께 관리해 작업 내용을 확인하기 쉬웠습니다.')
ON CONFLICT (review_id) DO NOTHING;

COMMIT;
