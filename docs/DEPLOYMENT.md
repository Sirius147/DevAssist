# DevAssist 데모 배포

## 백엔드

1. 필요할 경우 기본 브랜치 병합 후 DevMate의 **Publish backend image**를 수동 실행합니다. Render의 기본 배포는 이 작업과 독립적입니다. 검증 후 `ghcr.io/sirius147/devmate-backend:<commit-sha>` 태그의 컨테이너 이미지를 게시합니다.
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

## 서버 없는 초기 데모 · Render Blueprint + Vercel

신규 Render Blueprint는 운영 브랜치 `main`의 `render.yaml`로 연결합니다. 기존 운영 서비스와 Blueprint도 `main`을 사용합니다. Docker API, PostgreSQL 17, Redis 호환 Key Value를 같은 리전에 생성합니다. Web 서비스는 GitHub CI 검증이 통과한 변경을 배포하며, 배포 상태는 Actuator로 확인합니다. GitHub Actions의 GHCR 이미지는 별도 배포 대체 경로로 유지합니다.

무료 구성은 기능 확인용입니다. 무료 PostgreSQL이 30일 후 만료되고 웹 서버는 유휴 시 중단될 수 있습니다. Render에 저장한 OAuth 자격 증명은 백엔드 전용으로 관리합니다. RAG 데모가 필요하면 배포 후 비밀 환경 변수와 pgvector를 활성화합니다. [Render 무료 플랜](https://render.com/docs/free) · [Render Blueprint](https://render.com/docs/blueprint-spec)

Vercel에는 DevMate-frontend를 연결하고 VITE_API_BASE_URL을 Render의 HTTPS 주소로 지정합니다. 두 URL이 정해진 뒤 Render의 SPA Origin·리다이렉트 환경 변수와 OAuth 앱의 HTTPS 콜백을 등록합니다.

## main 병합 기준

`modernization`에서 백엔드 CI, 이미지 빌드, PostgreSQL 마이그레이션, 배포 헬스 체크를 확인하고 최신 프론트엔드와 주요 사용자 흐름을 검증합니다. 변경 검토와 남은 범위의 완료 후 `main`을 대상으로 PR을 병합합니다. 병합 직후 Render의 연결 브랜치를 `main`으로 전환하고 새 배포와 OAuth 경로를 다시 확인합니다.

## 실행 중인 백엔드 커밋 확인

GitHub CI가 성공한 뒤 Render에서 배포가 완료되면 공개 API의 `/actuator/info` 응답에 포함된 `build.revision`을 확인합니다. 값이 검증 대상 GitHub 커밋과 일치해야 해당 버전의 기능 검증을 시작할 수 있습니다. `/actuator/health`의 UP 응답은 프로세스 상태를 나타냅니다.

```powershell
$api = 'https://devmate-api-demo.onrender.com'
$health = Invoke-RestMethod "$api/actuator/health"
$revision = (Invoke-RestMethod "$api/actuator/info").build.revision
$expected = (git rev-parse origin/modernization).Trim()
if ($health.status -ne 'UP' -or $revision -ne $expected) {
    throw 'Render 상태 또는 배포 커밋을 확인하세요.'
}
```

`main`으로 브랜치를 전환한 뒤에는 `origin/main`의 커밋과 비교합니다.

## 백엔드 GitHub 저장소 이름 변경

제품명은 DevAssist이고 현재 백엔드 원격 저장소는 Sirius147/DevMate입니다. 이 저장소만 DevAssist로 변경하더라도 GitHub의 기존 저장소 URL과 Git 작업은 새 주소로 리다이렉트됩니다. 현재 CI는 저장소 이름을 지정해 가져오는 자체 액션을 사용하지 않습니다. 프론트엔드 Vercel 프로젝트는 별도 DevMate-frontend 저장소의 main에 연결되어 있습니다.

1. GitHub에서 백엔드 저장소 이름을 변경한 뒤 로컬 백엔드의 origin과 README·사이트·Notion의 GitHub 링크를 새 주소로 갱신합니다. 기존 이름을 다른 저장소에 재사용하면 리다이렉트가 끊깁니다.
2. 기존 Render 서비스의 Git 연결과 Blueprint의 연결을 각각 확인합니다. 두 설정 모두 새 저장소의 main을 바라봐야 합니다. 새 이름에서 CI 실행을 확인하고 자동 배포 완료 뒤 /actuator/info의 커밋을 비교합니다. 연결이 끊겼을 경우 기존 Render 서비스의 Git 연결을 갱신합니다.
3. 현재 프론트엔드 저장소와 운영 호스트를 유지하면 Vercel Git 연결, 프론트엔드 API 주소, CORS Origin과 OAuth 콜백 주소는 동일합니다. 프론트엔드 저장소 이름도 별도로 바꿀 경우 Vercel Git 연결을 확인합니다.
4. 수동 이미지 게시 워크플로는 GITHUB_REPOSITORY에서 이미지 이름을 만들므로, 백엔드 저장소 이름 변경 후 GHCR의 이미지 경로는 ghcr.io/sirius147/devassist-backend로 바뀝니다. 해당 이미지를 가져오는 소비자가 있다면 경로와 패키지 권한을 점검합니다. 현재 Render는 Git 저장소에서 Dockerfile을 빌드합니다.

[GitHub 저장소 이름 변경](https://docs.github.com/en/repositories/creating-and-managing-repositories/renaming-a-repository) · [Render Git 연결](https://render.com/docs/git-provider) · [Vercel Git 설정](https://vercel.com/docs/project-configuration/git-settings)
