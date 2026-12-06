# DevAssist 아키텍처와 사용자 흐름

DevAssist는 모집 중인 프로젝트를 팀의 작업 공간으로 이어 줍니다. 프로젝트별 권한을 서버에서 확인하며, 질의응답에서 제공되는 자료도 해당 프로젝트에 속합니다.

## 시스템 아키텍처

```mermaid
flowchart LR
    User["지원자 · 리더 · 참여자"] --> Web["Vercel · Vue SPA"]
    Web -->|"HTTPS REST · Bearer JWT"| API

    subgraph Render["Render · 백엔드"]
        API["Spring Boot REST API"]
        Auth["Spring Security · OAuth 2.0"]
        Work["모집 · 프로젝트 · 협업 · 알림 · 리뷰"]
        Rag["Spring AI · 자료 검색과 답변"]
        API --> Auth
        API --> Work
        API --> Rag
        Auth --> Cache[("Valkey / Redis")]
        Work --> Mapper["MyBatis"]
        Mapper --> Data[("PostgreSQL 17")]
        Rag -->|"프로젝트 자료 · 벡터 유사도"| Data
    end

    Auth <-->|"사용자 인증"| Providers["GitHub · Google"]
    Rag -.->|"생성 · 임베딩 활성화 시"| OpenAI["OpenAI API"]
    Actions["GitHub Actions · PostgreSQL 통합 테스트"] -->|"검증 통과 후 배포"| API
    Flyway["Flyway · 스키마 마이그레이션"] --> Data
```

| 경계 | 책임 |
| --- | --- |
| 브라우저와 OAuth | Vue가 페이지 전환과 입력을 담당합니다. 서버는 GitHub·Google 인증을 완료하고 사용자가 가진 프로젝트 권한을 검증합니다. |
| 애플리케이션과 저장소 | MyBatis가 PostgreSQL에 프로젝트와 협업 데이터를 저장합니다. Flyway는 스키마 이력을 적용하고, Valkey 또는 Redis는 단기 로그인 교환 코드를 관리합니다. |
| 프로젝트 자료와 생성 모델 | 서버가 접근 가능한 프로젝트 문서만 검색합니다. 생성·임베딩 활성화 시 OpenAI를 호출합니다. 답변에는 검색 근거를 표시하며 근거가 부족하면 추가 자료를 요청합니다. |
| 배포 | 프론트엔드 저장소와 백엔드 저장소를 따로 빌드합니다. Render 헬스 체크와 실행 커밋은 Actuator에서 확인합니다. |

## 사용자 유스케이스

```mermaid
flowchart LR
    Visitor["로그인 사용자"]
    Applicant["지원자"]
    Lead["리더"]
    Member["참여자"]

    Visitor --> SignIn(["GitHub · Google 로그인"])
    Visitor --> Discover(["프로젝트 검색과 상세 조회"])
    Visitor --> Inbox(["내 알림 조회와 읽음 처리"])
    Applicant --> Apply(["포지션 선택과 지원"])
    Applicant --> Status(["지원 상태 확인과 대기 중인 지원 취소"])
    Lead --> Create(["프로젝트 등록과 모집 인원 설정"])
    Lead --> Evaluate(["지원자 승인 · 거절"])
    Lead --> Lifecycle(["프로젝트 시작 · 완료"])
    Member --> Work(["API 명세 · 할 일 · 프로젝트 자료 관리"])
    Member --> Question(["자료 기반 질문과 답변 출처 확인"])
    Member --> Review(["완료 후 동료 리뷰 작성"])
```

사용자는 프로젝트마다 다른 역할을 맡을 수 있습니다. 리더도 자신이 운영하는 프로젝트의 참여자로 협업 화면을 사용합니다.

## 서비스 플로우

```mermaid
flowchart TD
    P["리더가 프로젝트 등록"] --> R["모집 중"]
    R --> S["지원자가 포지션을 선택해 지원"]
    S --> T["지원서와 수신자별 알림을 함께 저장"]
    T --> N["앱이 읽지 않은 알림을 조회 · 리더가 알림함 확인"]
    N --> D{"리더 판단"}
    D -->|거절| X["지원 이력에 거절 표시"]
    D -->|승인| A["지원 승인 · 대기 멤버 등록 · 인원 갱신"]
    A --> F{"정원 충족?"}
    F -->|아니요| R
    F -->|예| W["자동 시작 · 참여 전환"]
    R -->|리더 수동 시작| W
    W --> C["API 명세 · 할 일 · WBS 협업"]
    C --> Q{"자료에 질문?"}
    Q -->|예| G["프로젝트 권한 확인 · 관련 근거 검색"]
    G --> H{"근거가 충분한가?"}
    H -->|예| I["답변 · 출처 표시"]
    H -->|아니요| J["근거 부족 안내"]
    I --> C
    J --> C
    Q -->|리더가 완료 처리| K["완료 프로젝트"]
    K --> L["참여자가 동료 리뷰 작성"]
```

지원서가 저장될 때 리더에게 새 지원 알림을, 지원자에게 제출 확인 알림을 함께 저장합니다. 앱을 열어 둔 동안 읽지 않은 알림을 주기적으로 조회합니다. 알림함 조회는 읽음 상태를 바꾸지 않으며, 사용자가 직접 읽음 처리한 알림도 이력에 남습니다. 서버는 로그인한 수신자의 행만 조회·갱신합니다.

[프로젝트 소개 PDF](DevAssist-Overview.pdf) · [RAG 평가 결과](RAG_EVALUATION.md) · [배포와 검증](DEPLOYMENT.md)
