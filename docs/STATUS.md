# DevMate 개편 진행 현황

기준일 2026-12-07

| 영역 | 지금까지 완료한 범위 | 남은 범위 |
| --- | --- | --- |
| 백엔드 | 채팅 제거, Java 25·Maven, PostgreSQL·Flyway, Swagger, 합성 시드. 프로젝트·멤버십·지원·리뷰·알림·계정의 영속성을 MyBatis로 전환하고 JPA를 제거했다. PostgreSQL 통합 테스트를 통과했다. | GitHub CI 성공과 Render 실행 커밋 일치를 확인했다. |
| 프론트엔드 | Vue 저장소 분리. 모집·지원 심사·프로젝트 등록·협업 CRUD·완료·리뷰·RAG 출처 화면을 구현했다. 로그인 화면에는 GitHub·Google 버튼과 협업 보드 일러스트를 배치하고 토큰 입력을 제거했다. 로그아웃과 로그인 만료 안내를 명확히 했다. | DESIGN.md 기반 로그인 화면과 공통 UI 스타일을 Vercel에 배포했으며 공개 로그인 화면을 브라우저로 확인했다. 좁은 화면의 로그인과 두 운영 계정의 로그인 후 핵심 흐름을 확인했다. 저장소용 예시 캡처 정리가 남았다. |
| RAG | Spring AI 답변·근거 부족 안내·출처 표시, BM25·pgvector·RRF, 임베딩 재사용, 프로젝트 자료 관리, 정책별 실측 평가를 구현했다. | 공개 데모에서 발췌 답변·출처·근거 부족 안내를 검증했다. 운영 OpenAI 키 등록 이후 생성·벡터 검색 종단 검증이 남았다. |
| 배포 | Vercel과 Render 공개 URL, Render 헬스 체크·OpenAPI·CORS·OAuth 콜백을 확인했다. 사용자가 운영 GitHub·Google 로그인과 기능을 확인했다. | 최신 운영 버전에서 등록·지원·승인·협업·완료·리뷰를 검증했다. 저장소용 핵심 기능 스크린샷을 정리한다. |
| 병합 | 백엔드는 modernization에 푸시되고 main 대상 초안 PR이 열려 있다. 프론트엔드는 별도 저장소 main을 사용한다. | 완료 기준을 충족한 뒤 백엔드 PR을 병합하고, Render 연결 브랜치를 main으로 바꾼 뒤 다시 검증한다. |

[공개 DevMate](https://devmate-frontend-ten.vercel.app) · [백엔드 상태](https://devmate-api-demo.onrender.com/actuator/health) · [초안 PR](https://github.com/Sirius147/DevMate/pull/1) · [RAG 품질 비교](RAG_EVALUATION.md) · [배포 절차](DEPLOYMENT.md)
