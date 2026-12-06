# DevAssist

DevAssist는 사이드 프로젝트 팀의 모집과 협업을 한곳에서 관리하는 웹 애플리케이션입니다. 리더는 포지션별 팀원을 모집하고 지원서를 승인합니다. 참여자는 API 명세, 할 일, WBS를 관리하고 프로젝트 자료를 바탕으로 질문할 수 있습니다.

[운영 데모](https://devmate-frontend-ten.vercel.app/) · [Notion 소개](https://palm-stem-978.notion.site/DevAssist-42ec1d551b8381ad8111e594d804e7db) · [Swagger UI](https://devmate-api-demo.onrender.com/swagger-ui/index.html) · [Vue 프론트엔드](https://github.com/Sirius147/DevMate-frontend) · [프로젝트 소개 PDF](docs/DevAssist-Overview.pdf)

## 주요 기능

| 사용자 | 할 수 있는 일 |
| --- | --- |
| 지원자 | GitHub 또는 Google 로그인, 프로젝트 검색, 포지션 지원, 지원 이력 조회와 대기 중인 지원 취소 |
| 리더 | 프로젝트 등록, 포지션별 인원 설정, 새 지원 알림 확인, 지원자 승인·거절, 프로젝트 시작·완료 |
| 참여자 | API 명세·할 일·프로젝트 자료 관리, 문서 근거 질의와 출처 확인, 완료 후 동료 리뷰 작성 |

정원까지 승인하면 프로젝트가 자동으로 시작되고 대기 중인 멤버가 참여자로 전환됩니다. 리더는 정원이 차기 전에 프로젝트를 시작할 수도 있습니다. 승인, 인원 변경, 참여 전환은 같은 트랜잭션에서 처리합니다.

지원서를 제출하면 저장 트랜잭션에서 리더의 알림함에 새 알림을 기록합니다. 앱을 열어 둔 동안 주기적으로 읽지 않은 알림을 확인해 메뉴에 표시합니다. 로그인한 사용자는 자신의 알림만 볼 수 있으며, 직접 읽음 처리한 알림도 이력에 남습니다. 알림은 앱 안에서 표시됩니다.

로그인 후 마이페이지에서 닉네임, 소개, 포지션, 지역, 숙련도, 협업 방식을 수정하고 이메일을 확인할 수 있습니다. 전체 이메일 주소로 사용자를 검색해 공개 프로필을 열거나, 프로젝트 상세에서 팀장과 참여 중인 팀원, 시작을 기다리는 팀원을 확인할 수 있습니다. 지원자 목록은 리더만 봅니다.

## 아키텍처

```mermaid
flowchart LR
    Browser["사용자 브라우저"] --> SPA["Vercel · Vue SPA"]
    SPA -->|"HTTPS · REST · JWT"| API["Render · Spring Boot"]
    API <-->|"OAuth 2.0"| Identity["GitHub · Google"]
    API -->|"MyBatis · Flyway"| DB[("PostgreSQL")]
    API -->|"로그인 교환 코드"| KV[("Valkey / Redis")]
    API --> RAG["프로젝트 자료 검색 · Spring AI"]
    RAG -->|"BM25 · 벡터 유사도"| DB
    RAG -.->|"생성 · 임베딩 활성화 시"| OpenAI["OpenAI"]
```

[시스템 구성·사용자 유스케이스·서비스 흐름 전체 보기](docs/ARCHITECTURE.md)

- **백엔드** · Java 25, Spring Boot, Maven, MyBatis, Spring Security, Spring AI
- **데이터** · PostgreSQL 17, Flyway, pgvector, Valkey 또는 Redis
- **프론트엔드** · Vue 3, Vite, 반응형 SPA
- **배포** · GitHub Actions에서 PostgreSQL 통합 테스트를 실행합니다. Vercel은 프론트엔드를, Render는 백엔드 컨테이너를 배포합니다. 백엔드 배포 버전은 `/actuator/info`의 `build.revision`으로 확인합니다.

## 프로젝트 문서 질의응답

검색 대상은 해당 프로젝트의 개요, API 명세, 할 일과 사용자가 등록한 요구사항·WBS·회의록·지침입니다. 기본 검색은 BM25를 사용합니다. 벡터 검색을 켜면 pgvector 유사도 결과를 RRF로 합칩니다. 답변에 근거 문서가 표시되며, 근거가 부족하면 관련 자료를 추가하거나 질문을 구체화하도록 안내합니다. 운영 환경의 답변 생성은 OpenAI 설정과 생성 옵션으로 제어합니다.

`전체 api 목록을 조회해주세요`처럼 전체 목록을 요청하면 프로젝트에 등록된 명세를 직접 조회합니다. 명세 5개를 사용한 고정 평가에서 기존 BM25 검색은 3개를 근거로 가져왔고, 직접 조회는 5개 전체와 항목별 출처를 반환했습니다. 이 수치는 목록의 완전성을 비교한 결과입니다. 수정 전 운영에서 같은 명세 5개에 `조회해주세요`로 질문했을 때는 근거 부족 안내가 표시됐고 출처는 0개였습니다. [질의 의도 실험과 에이전트 확장 검토](docs/RAG_INTENT_ROUTING.md)

합성 문서 4개와 질문 5개로 검색 정책을 비교했습니다. 답변이 가능한 4개 질문에서 필수 사실 충족과 올바른 출처 표시는 초기 BM25 정책의 **2/4**에서 하이브리드 정책의 **4/4**로 개선됐습니다. 같은 실험에서 평균 응답은 **1,270ms에서 2,044ms**로 늘었습니다. 개선 정책은 청크 1,200자, 겹침 120자, 최대 근거 3개를 사용합니다. [평가 데이터·정책·측정 범위](docs/RAG_EVALUATION.md)

[운영 RAG 화면](docs/screenshots/06-rag-inventory-lookup.jpg)에서는 합성 프로젝트의 API 명세 6개와 항목별 출처 6개를 확인할 수 있습니다.

## 데모 데이터

합성 프로젝트에는 모집·진행·완료 상태와 API 명세, 할 일, WBS, 리뷰가 들어 있습니다. 선택 적용하는 확장 시드는 API 명세 8개와 자료 2개를 추가합니다. 적용 후 공유 책장에는 도서·대여 API 7개, 공공시설 지도에는 운영시간·접근성 등을 확인하는 API 6개가 있습니다. 같은 경로에 HTTP 메서드가 다른 명세도 포함해 전체 목록이 개별 명세를 빠뜨리지 않는지 확인할 수 있습니다. [데모 구성과 검증 시나리오](docs/DEPLOYMENT.md)

## 로컬 실행

JDK 25, Maven, Docker Compose가 필요합니다. 프론트엔드를 로컬에서 띄우려면 Node.js와 npm도 설치합니다.

```bash
docker compose up -d
mvn verify
```

`mvn verify`는 로컬 PostgreSQL을 대상으로 통합 테스트를 실행하며, 테스트용 `devmate_test` 스키마를 Flyway가 관리합니다. PostgreSQL의 마이그레이션 검증도 실행하려면 `DEVMATE_RUN_POSTGRES_MIGRATION_TEST=true`를 지정합니다.

백엔드 실행 전 `JWT_SECRET`과 사용할 로그인 제공자의 OAuth 자격 증명을 환경 변수로 설정합니다. 백엔드를 처음 시작하면 Flyway가 스키마를 생성합니다.

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

프론트엔드 저장소에서 `npm ci`와 `npm run dev`를 실행합니다. 로컬 백엔드 Swagger는 `http://localhost:8080/swagger-ui/index.html`에서 확인할 수 있습니다. RAG 활성화, OAuth 콜백, 합성 데이터 및 배포 검증 절차는 배포 문서를 참고하세요.


## UI 설계 참고

Vue의 프로젝트 등록 단계, 메뉴 강조 표시, 로그인 배경 모션을 구성할 때 React Bits의 인터랙션을 참고했습니다.

[Stepper](https://reactbits.dev/components/stepper) · [Flowing Menu](https://reactbits.dev/components/flowing-menu) · [Prism](https://reactbits.dev/backgrounds/prism)

## 문서

- [아키텍처·유스케이스·서비스 흐름](docs/ARCHITECTURE.md)
- [운영 실행 화면](docs/SCREENSHOTS.md)
- [배포 및 운영 검증](docs/DEPLOYMENT.md)
- [RAG 정책 및 품질 평가](docs/RAG_EVALUATION.md)
- [진행 현황](docs/STATUS.md) · [작업 기록](docs/WORK_LOG.md)
- [라이선스](LICENSE)
