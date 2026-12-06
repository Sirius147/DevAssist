# DevMate 데모 배포

## 백엔드

1. DevMate의 `modernization` 푸시가 **Publish backend image**를 실행합니다. 검증 후 `ghcr.io/sirius147/devmate:<commit-sha>` 태그의 컨테이너 이미지를 게시합니다.
2. HTTPS가 구성된 컨테이너 호스트에 이미지를 올리고 Spring Boot 포트 8080을 연결합니다. DB와 Redis에 연결할 수 있는 네트워크를 사용합니다.
3. DATASOURCE_URL·DATASOURCE_USERNAME·DATASOURCE_PASSWORD, DEVMATE_REDIS_HOST·DEVMATE_REDIS_PORT, JWT_SECRET, GITHUB_CLIENT_ID·GITHUB_CLIENT_SECRET, GOOGLE_CLIENT_ID·GOOGLE_CLIENT_SECRET를 호스트 환경에 지정합니다. 관리형 Redis가 요구하면 DEVMATE_REDIS_PASSWORD와 DEVMATE_REDIS_SSL을 설정합니다.
4. DEVMATE_FRONTEND_URL과 DEVMATE_FRONTEND_ALLOWED_ORIGINS에 배포된 Vue 앱 주소와 Origin을 설정합니다. OAuth 앱 콜백에는 백엔드 HTTPS 주소 뒤에 `/login/oauth2/code/github`, `/login/oauth2/code/google`을 붙입니다.
5. 새 데이터베이스를 사용해 Flyway를 실행하고 `/actuator/health`가 `UP`인지 확인합니다. 데모 DB에는 합성 시드만 사용합니다. RAG 생성을 켤 경우 해당 호스트에 OpenAI 키를 지정하고, 벡터 검색을 켤 경우 pgvector 활성화 SQL을 적용합니다.

## 프론트엔드

Vercel에서 DevMate-frontend 저장소를 가져오고, 빌드 환경 변수 VITE_API_BASE_URL에 백엔드 HTTPS URL을 지정합니다. Vite 설정은 저장소의 `vercel.json`에 정의되어 있습니다.

## 배포 후 검증과 예시 캡처

| 시나리오 | 확인할 결과 |
| --- | --- |
| GitHub·Google 로그인 | 제공자 인증 후 SPA에서 프로젝트 목록 표시 |
| 프로젝트 모집 | 등록, 검색 필터, 지원 제출, 리더 승인 후 참여 목록 표시 |
| API 명세·할 일 | 등록·수정, 완료 토글, 삭제 결과 |
| 자료 기반 질의 | 시드 API 또는 WBS 답변과 출처, 미등록 기능 질문에 근거 부족 안내 |
| 프로젝트 완료·리뷰 | 완료 목록 조회 및 참여자 리뷰 등록 |
| API 명세 | Swagger UI에서 보호된 엔드포인트와 Bearer 인증 표시 |

배포 검증에는 합성 프로젝트를 사용하고, 캡처에는 자격 증명과 개인 계정 정보가 노출되지 않도록 합니다.
