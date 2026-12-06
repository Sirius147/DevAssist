# DevMate 아키텍처와 사용자 흐름

## 아키텍처

```mermaid
flowchart LR
    Browser["사용자 브라우저"] --> SPA["DevMate-frontend · Vue SPA"]
    SPA -->|"HTTPS · Bearer JWT"| API["DevMate · Spring Boot REST API"]
    API --> Auth["Spring Security · OAuth2 · JWT"]
    Auth --> Redis["Redis · 리프레시 토큰"]
    API --> Data["MyBatis · 일부 기존 JPA"]
    Data --> Pg["PostgreSQL · 프로젝트 및 협업 데이터"]
    API --> Search["프로젝트 자료 검색 · BM25 / RRF"]
    Search -->|"코사인 거리 질의"| Pg
    Search -->|"임베딩 · 선택적 활성화"| AI["OpenAI API"]
    API -->|"근거 기반 답변 · 선택적 활성화"| AI
```

SPA와 백엔드는 각각 독립적으로 빌드합니다. OpenAI 관련 비밀값은 백엔드 실행 환경에만 설정합니다.

## 사용자 유스케이스

```mermaid
flowchart LR
    Candidate["지원자"] --> Find["프로젝트 검색"]
    Candidate --> Apply["지원서 제출·취소 및 상태 조회"]
    Leader["프로젝트 리더"] --> Publish["프로젝트 등록"]
    Leader --> Screen["지원자 조회·승인·거절"]
    Leader --> Lifecycle["프로젝트 시작·완료"]
    Member["프로젝트 참여자"] --> Work["API 명세와 할 일 관리"]
    Member --> Ask["자료 기반 질문과 출처 확인"]
    Member --> Review["완료 프로젝트 리뷰"]
```

## 모집에서 협업까지

```mermaid
flowchart TD
    Publish["리더가 프로젝트 등록"] --> Recruiting["모집 중"]
    Recruiting --> Submit["지원자가 포지션을 선택해 지원"]
    Submit --> Decision{"리더 판단"}
    Decision -->|거절| Rejected["지원 이력에 거절 상태 표시"]
    Decision -->|승인| Approved["지원 상태와 멤버십 및 모집 인원 갱신"]
    Approved --> Full{"정원 충족?"}
    Full -->|아니요| Recruiting
    Full -->|예| Working["프로젝트 자동 시작 · 참여 전환"]
    Recruiting -->|리더가 수동 시작| Working
    Working --> Collaboration["명세·할 일 관리 및 프로젝트 질의"]
    Collaboration --> Completed["리더가 완료 처리"]
    Completed --> Review["참여자가 프로젝트 리뷰 작성"]
```
