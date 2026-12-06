# DevAssist 진행 현황

기준일 2026-12-07

| 영역 | 완료한 범위 |
| --- | --- |
| 백엔드 | Java 25·Maven, PostgreSQL·Flyway, MyBatis, Swagger. 지원·승인·협업·리뷰·계정 흐름을 통합 테스트했다. 데모 시드와 벡터 확장을 적용했다. |
| 프론트엔드 | Vue SPA를 별도 저장소에 배포했다. DevAssist 이름, 소셜 로그인, 상태 카드, 그룹형 메뉴, 3단계 등록, 자료 및 답변 출처 화면을 운영에서 확인했다. |
| RAG | BM25·pgvector·RRF와 임베딩 재사용을 구현했다. 운영에서 생성 답변·출처·근거 부족 응답을 확인했고, 공통 단어가 없는 영문 질의가 한글 WBS와 API 명세를 찾아 인용함을 확인했다. |
| 문서 | 프로젝트 소개 README, 아키텍처·유스케이스·서비스 흐름 Mermaid, 5쪽 PDF와 운영 캡처 5장을 작성했다. |
| 배포 | Vercel과 Render가 운영 중이다. 배포 커밋은 Actuator info에서 확인한다. 병합 및 배포 전환 이력은 GitHub PR과 Render 배포 이력에서 확인한다. |

[공개 DevAssist](https://devmate-frontend-ten.vercel.app/) · [백엔드 상태](https://devmate-api-demo.onrender.com/actuator/health) · [PR](https://github.com/Sirius147/DevAssist/pull/1) · [작업 기록](WORK_LOG.md)
