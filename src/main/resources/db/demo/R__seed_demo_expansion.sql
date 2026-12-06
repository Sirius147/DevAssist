-- Keep the shipped seed intact. These negative IDs are reserved for the expanded demo.
-- Reuse existing synthetic users without granting access to any authenticated identity.

INSERT INTO project (project_id, created_at, updated_at, title, short_description,
                     project_status, collaborate_style, preferred_region, project_level,
                     start_date, end_date, recruit_size, current_size,
                     backend_members, current_backend, frontend_members, current_frontend,
                     design_members, current_design, pm_members, current_pm)
VALUES
    (-211, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '모두의 산책 지도',
     '경사로와 휴식 공간 정보를 모아 누구나 자신의 이동 여건에 맞는 산책로를 고르는 지도입니다. 화면 설계와 데이터 정리를 함께할 팀원을 찾습니다.',
     'RECRUITING', 'ONLINE', 'GYEONGGIDO', 'NOVICE',
     CURRENT_DATE + 7, CURRENT_DATE + 50, 3, 1, 1, 1, 1, 0, 1, 0, 0, 0),
    (-212, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '로컬 마켓 알림',
     '주말 장터 일정과 입점 소식을 한곳에 모으는 동네 장터 달력입니다. 서버 연동과 일정 운영을 맡을 팀원을 모집합니다.',
     'RECRUITING', 'OFFLINE', 'GANGWONDO', 'BEGINNER',
     CURRENT_DATE + 10, CURRENT_DATE + 55, 3, 1, 1, 0, 1, 1, 0, 0, 1, 0),
    (-213, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '공유 책장',
     '소규모 독서 모임에서 책을 등록하고 대여 가능 여부를 확인하는 도구입니다. 대여 승인과 반납 기록까지 검증하고 있습니다.',
     'IN_PROGRESS', 'HYBRID', 'SEOUL', 'INTERMEDIATE',
     CURRENT_DATE - 12, CURRENT_DATE + 16, 2, 2, 1, 1, 1, 1, 0, 0, 0, 0),
    (-214, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, '텀블러 스탬프',
     '다회용 컵을 사용한 방문 횟수를 기록하고 주간 참여 현황을 보여주는 데모를 완성했습니다.',
     'COMPLETED', 'ONLINE', 'JEJUDO', 'BEGINNER',
     CURRENT_DATE - 42, CURRENT_DATE - 9, 2, 2, 1, 1, 1, 1, 0, 0, 0, 0)
ON CONFLICT (project_id) DO NOTHING;

INSERT INTO membership (membership_id, created_at, updated_at, project_id, user_id,
                        membership_role, membership_status)
VALUES
    (-311, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -211, -101, 'LEADER', 'PARTICIPATION'),
    (-312, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -212, -102, 'LEADER', 'PARTICIPATION'),
    (-313, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, -101, 'LEADER', 'PARTICIPATION'),
    (-314, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, -103, 'MEMBER', 'PARTICIPATION'),
    (-315, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -214, -101, 'LEADER', 'PARTICIPATION'),
    (-316, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -214, -102, 'MEMBER', 'PARTICIPATION')
ON CONFLICT DO NOTHING;

INSERT INTO application (application_id, created_at, updated_at, project_id, user_id,
                         apply_position, application_status, content)
VALUES
    (-411, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -211, -103, 'FRONTEND', 'STANDBY',
     '산책로 접근성 표시를 작은 화면에서도 읽기 쉽게 구현하겠습니다.'),
    (-412, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, -103, 'FRONTEND', 'APPROVAL',
     '책 검색과 대여 현황을 묶어 한 화면으로 구현하겠습니다.')
ON CONFLICT DO NOTHING;

INSERT INTO doc (doc_id, created_at, updated_at, project_id, name, method, path, parameter, response_example)
VALUES
    (-511, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '대여 가능 도서 조회', 'GET', '/api/books',
     'available: true면 대여 가능한 책만 조회, q: 제목 검색어, page: 0부터 시작',
     '{"items":[{"id":12,"title":"샘플 도서","available":true}],"totalCount":1}'),
    (-512, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '책 대여 요청', 'POST', '/api/loans',
     'bookId: 대여할 책 ID, dueDate: yyyy-MM-dd. 이미 대여 중인 책은 HTTP 409.',
     '{"id":31,"bookId":12,"status":"REQUESTED","dueDate":"2026-12-21"}'),
    (-513, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '대여 반납 기록', 'PUT', '/api/loans/{id}/return',
     'id: 대여 기록 ID. 실제 반납 시각은 서버에서 기록.',
     '{"id":31,"status":"RETURNED","returnedAt":"2026-12-21T09:30:00+09:00"}'),
    (-514, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -214, '주간 스탬프 요약', 'GET', '/api/stamps/weekly',
     'weekStart: 집계 주 시작일(월요일, yyyy-MM-dd)',
     '{"weekStart":"2026-12-07","visits":4,"goal":5}')
ON CONFLICT (doc_id) DO NOTHING;

INSERT INTO to_do_list (to_do_list_id, created_at, updated_at, project_id, title, "position",
                        content, priority, start_date, end_date, done)
VALUES
    (-611, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '대여 목록 화면 연결', 'FRONTEND',
     '대여 가능 필터와 빈 결과 상태를 연결하고 페이지 이동 후 필터가 유지되는지 확인합니다.',
     'HIGH', CURRENT_DATE, CURRENT_DATE + 1, false),
    (-612, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '동시 대여 요청 검증', 'BACKEND',
     '같은 책에 두 요청이 동시에 도착할 때 하나만 성공하고 다른 요청에는 HTTP 409를 반환하는지 확인합니다.',
     'HIGH', CURRENT_DATE, CURRENT_DATE + 2, false),
    (-613, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '반납 이력 저장 확인', 'BACKEND',
     '반납을 처리하면 반납 시각이 기록되고 도서 검색에서 다시 대여 가능으로 표시됩니다.',
     'MEDIUM', CURRENT_DATE - 5, CURRENT_DATE - 2, true),
    (-614, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -214, '목표 스탬프 화면 점검', 'FRONTEND',
     '주간 목표와 현재 방문 횟수가 0부터 목표 달성까지 올바르게 표시되는지 점검했습니다.',
     'LOW', CURRENT_DATE - 17, CURRENT_DATE - 12, true)
ON CONFLICT (to_do_list_id) DO NOTHING;

INSERT INTO knowledge_document (document_id, project_id, category, title, content)
VALUES
    (-811, -202, 'WBS', '공공시설 지도 당일 작업',
     '오늘은 시설 목록 화면의 빈 검색 결과와 페이지 이동을 확인합니다. 완료 기준은 검색 결과가 없을 때 빈 지도 대신 안내 문구가 표시되고, 다음 페이지에서도 선택한 구 필터가 유지되는 것입니다. 담당 포지션은 프론트엔드입니다.'),
    (-812, -202, 'REQUIREMENTS', '공공시설 지도 응답 규칙',
     '시설 조회는 구 이름과 페이지 번호를 받습니다. 운영 시간이 없는 시설에는 운영 시간 미제공 안내를 표시합니다. 운영 시간 데이터가 없을 때 임의의 시간을 채우지 않습니다.'),
    (-813, -213, 'OVERVIEW', '공유 책장 프로젝트 개요',
     '공유 책장은 작은 독서 모임이 보유 도서와 대여 기록을 함께 관리하는 서비스입니다. 이번 릴리스의 범위는 대여 가능 도서 검색, 대여 신청, 반납 기록입니다. 결제와 택배 배송은 범위에 포함하지 않습니다.'),
    (-814, -213, 'WBS', '공유 책장 당일 작업과 완료 기준',
     '오늘 프론트엔드는 대여 가능 필터가 페이지 이동 후에도 유지되는지 확인합니다. 백엔드는 같은 책을 동시에 요청하는 두 사용자 중 한 명만 성공하고 다른 요청에는 HTTP 409를 반환하는지 검증합니다. 두 시나리오가 모두 통과하면 오늘 작업을 완료로 기록합니다.'),
    (-815, -213, 'PROGRESS', '공유 책장 주간 진행 기록',
     '반납 시각 저장과 도서의 대여 가능 상태 복구를 확인했습니다. 현재 진행 중인 작업은 검색 화면 연동과 동시 대여 요청 검증입니다. 다음 작업은 검색 결과가 없을 때 표시하는 안내 문구의 접근성 확인입니다.'),
    (-816, -213, 'GUIDELINES', '공유 책장 API 오류 처리 지침',
     'HTTP 409는 이미 대여 중인 책에 대한 충돌을 의미합니다. 화면은 목록을 새로고침하고 다른 책을 고를 수 있도록 안내합니다. 입력 오류는 HTTP 400으로 구분하고 사용자가 수정할 수 있는 항목을 알려줍니다.'),
    (-817, -214, 'PROGRESS', '텀블러 스탬프 완료 기록',
     '주간 스탬프 요약과 목표 달성 화면을 검증했습니다. 완료 시점의 범위에는 방문 횟수 기록과 주간 목표 표시가 포함됩니다. 상점별 통계는 후속 기능으로 남겼습니다.')
ON CONFLICT (document_id) DO NOTHING;

INSERT INTO review (review_id, project_id, user_id, star, content)
VALUES
    (-711, -214, -101, 5, '완료 기준을 팀 문서로 합의해 화면과 API가 같은 집계 규칙을 따랐습니다.'),
    (-712, -214, -102, 4, '주간 목표를 함께 확인하기 쉬웠습니다. 다음에는 빈 기록 화면도 일찍 검증하면 좋겠습니다.')
ON CONFLICT DO NOTHING;
