-- Supplemental RAG scenarios for existing synthetic projects. Negative IDs leave
-- user-owned API specifications and project memberships untouched.

INSERT INTO doc (doc_id, created_at, updated_at, project_id, name, method, path, parameter, response_example)
VALUES
    (-521, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '도서 상세 조회', 'GET', '/api/books/{id}',
     'id: 도서 ID. 존재하지 않는 도서는 HTTP 404.',
     '{"id":12,"title":"샘플 도서","available":true,"tags":["문학"]}'),
    (-522, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '신규 도서 등록', 'POST', '/api/books',
     'title: 도서 제목, isbn: ISBN-13. 도서 관리 권한 필요.',
     '{"id":13,"title":"신규 샘플 도서","available":true}'),
    (-523, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '대여 요청 상세 조회', 'GET', '/api/loans/{id}',
     'id: 대여 요청 ID. 본인 요청의 상태와 반납 예정일을 조회.',
     '{"id":31,"bookId":12,"status":"REQUESTED","dueDate":"2026-12-21"}'),
    (-524, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -213, '대여 요청 취소', 'DELETE', '/api/loans/{id}',
     'id: 대여 요청 ID. REQUESTED 상태만 취소 가능. 성공 시 HTTP 204와 빈 본문.',
     NULL),
    (-525, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '행정구역 목록 조회', 'GET', '/api/districts',
     'q: 구 이름 검색어. 비어 있으면 지도에서 사용하는 구 전체를 조회.',
     '{"items":[{"code":"11010","name":"샘플구"}]}'),
    (-526, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '시설 운영시간 조회', 'GET', '/api/facilities/{id}/hours',
     'id: 시설 ID, date: yyyy-MM-dd. 운영 시간이 미등록이면 openingHours는 null.',
     '{"id":1,"date":"2026-12-21","openingHours":{"open":"09:00","close":"18:00"}}'),
    (-527, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '시설 접근성 조회', 'GET', '/api/facilities/{id}/accessibility',
     'id: 시설 ID. 해당 시설의 접근성 확인 항목을 반환.',
     '{"id":1,"stepFreeEntrance":true,"accessibleParking":false}'),
    (-528, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, -202, '시설 휴관 일정 조회', 'GET', '/api/facilities/{id}/closures',
     'id: 시설 ID, from과 to: 조회 기간(yyyy-MM-dd). 휴관 일정이 없으면 빈 배열.',
     '{"items":[{"date":"2026-12-25","reason":"공휴일"}]}')
ON CONFLICT (doc_id) DO NOTHING;

INSERT INTO knowledge_document (document_id, project_id, category, title, content)
VALUES
    (-821, -213, 'REQUIREMENTS', '대여 요청 취소와 반납 기준',
     '대여 요청 취소는 승인 전 REQUESTED 상태에만 적용됩니다. 취소 성공 시 빈 응답을 사용합니다. 이미 대여를 시작한 책은 취소 대신 반납 절차를 진행합니다. 대여 이력을 유지하기 위해 승인된 요청을 삭제하지 않습니다.'),
    (-822, -202, 'GUIDELINES', '지도 조회 결과 표시 기준',
     '휴관 일정이 없는 시설은 휴관 없음으로 표시합니다. 운영 시간이 미등록인 시설은 운영 시간 안내가 없다고 표시하며 휴관으로 해석하지 않습니다. 접근성 정보는 확인된 값만 표시합니다.')
ON CONFLICT (document_id) DO NOTHING;
