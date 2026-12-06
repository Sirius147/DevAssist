# DevMate

[아키텍처와 사용자 흐름](docs/ARCHITECTURE.md) · [진행 현황](docs/STATUS.md) · [개편 작업 기록](docs/WORK_LOG.md) · [데모 배포](docs/DEPLOYMENT.md)

### 로컬 데모 데이터

PostgreSQL과 Redis는 `docker compose up -d`로 실행합니다. 백엔드를 로컬 프로필로 한 번 시작해 Flyway 마이그레이션을 적용한 다음, 저장소 루트의 PowerShell에서 아래 명령으로 샘플 데이터를 넣습니다.

```powershell
Get-Content scripts/db/seed-demo.sql -Raw -Encoding utf8 |
    docker compose exec -T postgres psql -U devmate -d devmate -v ON_ERROR_STOP=1
```

모집·진행·완료 프로젝트와 지원서, API 명세, 할 일, 리뷰가 생성됩니다. 같은 스크립트를 다시 실행해도 이미 생성된 샘플 행을 덮어쓰지 않습니다. 샘플 사용자는 합성 데이터이며 소셜 로그인 계정과 연결되어 있지 않습니다.


백엔드 실행 후 Swagger UI는 "/swagger-ui/index.html", OpenAPI 명세는 "/v3/api-docs"에서 확인할 수 있습니다. 보호된 프로젝트 API를 호출할 때는 Swagger의 **Authorize**에 JWT를 입력합니다.

백엔드 빌드에는 JDK 25와 Maven을 사용합니다. 로컬 PostgreSQL을 실행한 상태에서 mvn verify로 테스트와 패키징을 수행합니다. 통합 테스트는 Flyway로 관리하는 devmate_test 스키마를 사용합니다. GitHub Actions에서는 PostgreSQL 서비스를 시작한 뒤 같은 명령을 실행합니다.
<BR/><BR/>

<img width="512" height="512" alt="image" src="https://github.com/user-attachments/assets/3ae93a90-7015-403d-ac21-46397fd92902" />
<BR/>

|<img src="https://avatars.githubusercontent.com/iamyeongg" width="100" height="100"/>|<img src="https://avatars.githubusercontent.com/Sirius147" width="100" height="100"/>|  <BR/>
  |[@iamyeongg](https://github.com/iamyeongg)      |[@Sirius147](https://github.com/Sirius147)|

<BR/><BR/>

---

<BR/>

**💪 프로젝트 개요**


- **실력을 높이고** 싶고,  **비전이 같은 파트너**를 만나고 싶거나, **추구하는 개발 환경이 비슷한 동료**를 구하는 **개발자/ 예비 개발자/ 취준생 들이 프로젝트를 인원을 모집하거나 지원하며 진행하는 프로젝트를 효율적 관리를 도우는**  플랫폼

<BR/>
  
---

<BR/>

### 📊 핵심 기능
---
<BR/>

### 1. 로그인/ 마이페이지

- **OAuth2 기반 Github / Google 소셜 로그인**
- **자체 JWT 발급을 통한 인증** 서비스 (무상태 서버)
    - **ACCESS** 토큰을 통한 접근, **REFRESH** 토큰을 통해 갱신
    - 만료 시 재로그인으로 유저 인증 최적화
    - **redis**를 통한 간단한 **token** 검증 시스템
- 닉네임, 지역, 기술 스택, 개발 실력(전문/중급/초급/입문), 개인 평판,  원**하는 그룹 성향을 통한 유저 관리, 수정 기능**
    
    
<BR/><BR/>

### 2. 프로젝트 찾기

- **지역, 실력, 선호 개발 환경 등 다양한 검색 조건 기반으로 프로젝트 맵핑**

  <BR/><BR/>

### 3. 새 프로젝트

- 유저 선호 기반으로 자체 프로젝트 모집
    - **시작일, 종료일**
    - **목표 환경**
    - **원하는 파트너 및 원하는 인원 설정**
 
      <BR/><BR/>

### 4. 나의 프로젝트

- 모집 중 프로젝트 페이지 →  내가 직접 프로젝트 공고를 통해 맞는 동료를 구할 수 있음
    - 지원서 확인, 지원 승인 거부
- 완료 프로젝트 페이지
    - **프로젝트 종합 평가/ peer review 확인**
    - 목록에서 상시 확인 가능
    - **개인 평판 업데이트** 기능
- 참여 프로젝트 페이지 → 현재 참여 중인 프로젝트 목록 확인

    - Todo LIst
        - 협업 필수 작업 작성 및 관리
        - 우선순위 기반 정렬, 동순위 시 종료일 기반 정렬로 **유저에게 작업 가이드라인 제시**
    - API 관리
        - 팀 프로젝트의 api 명세서를 직접 작성 및 관리를 통해 효율적인 프로젝트 설계를 도움
        - 간편한 작성 포맷으로, **자유롭고 활발한 관리를 통한 협업** 극대화
- 지원한 프로젝트
    - 지원한 프로젝트 상태 확인
    - 수락, 거부, 대기 등
 
      <BR/><BR/>

### 5. 프로젝트 지원

- 메인 페이지에서 프로젝트 목록 제공 (시간 순)
    - **원하는 프로젝트** 조건에 있는 프로젝트 **실 지원** 기능
    - **프로젝트 리더에게 알림 전송** 및 수락/거부 액션 가능
 
      <BR/><BR/>

### 6. 알림

- 지원서 제출, 지원서 승인/거부, 프로젝트 시작, 채팅 등 **인 앱 알림** 기능
    - **알림 이벤트 발생 시 서비스 메인 페이지에서 알림 여부를 유저에게 UI로 알림**
    - 유저가 알림 확인 시 해당 알림 읽음 처리

	<BR/><BR/>

### 7. EC2 인스턴스 기반 서버 + GITHUB ACTIONS 자동화

- CI/CD를 통해 서비스 상시 제공 및 정상화

<BR/><BR/>

---
<BR/>

### 🤝 기술 스택

<BR/><BR/>

**LANGUAGE & FRAMEWORK** </BR>
![java](https://github.com/user-attachments/assets/a9cd03e7-07d6-477e-b3dd-32e7a6ae1e08)
![jpa](https://github.com/user-attachments/assets/dd9fdaec-6850-4401-9c67-af2da34ddf5d) 
![Spring](https://img.shields.io/badge/spring-%236DB33F.svg?style=for-the-badge&logo=spring&logoColor=white)
![MyBatis](https://img.shields.io/badge/MyBatis-SQL%20Mapper-222222?style=for-the-badge)
<img src="https://img.shields.io/badge/SpringBoot-10B146?style=for-the-badge&logo=SpringBoot&logoColor=white">
</BR> </BR>

**DB** </BR>
![MySQL](https://img.shields.io/badge/mysql-4479A1.svg?style=for-the-badge&logo=mysql&logoColor=white)
![Redis](https://img.shields.io/badge/redis-%23DD0031.svg?style=for-the-badge&logo=redis&logoColor=white)
![amazon](https://github.com/user-attachments/assets/0713b793-2d1e-40df-b31a-0005c2d18625)
</BR> </BR>

**SECURITY** </BR>

![jwt](https://github.com/user-attachments/assets/83bddf8b-d556-4e60-8391-2074704103c4)
<img src="https://img.shields.io/badge/SpringSecurity-3B66BC?style=for-the-badge&logo=SpringSecurity&logoColor=white"> </BR> </BR>


**CI/CD** </BR>
![Docker](https://img.shields.io/badge/docker-%230db7ed.svg?style=for-the-badge&logo=docker&logoColor=white)
![GitHub](https://img.shields.io/badge/github-%23121011.svg?style=for-the-badge&logo=github&logoColor=white)
![EC2](https://github.com/user-attachments/assets/4869b01e-be93-4da6-9d18-8d098e3b1971)
![image](https://github.com/user-attachments/assets/5e1795a5-88c5-4411-93cd-8afcf16d781e)
![YAML](https://img.shields.io/badge/yaml-%23ffffff.svg?style=for-the-badge&logo=yaml&logoColor=151515)
![Linux](https://img.shields.io/badge/Linux-FCC624?style=for-the-badge&logo=linux&logoColor=black)
![GitHub Actions](https://img.shields.io/badge/github%20actions-%232671E5.svg?style=for-the-badge&logo=githubactions&logoColor=white)

**IDE** </BR>

![postman](https://github.com/user-attachments/assets/4bcd5043-6841-4cd1-b864-dec4dc39f918)
![IntelliJ IDEA](https://img.shields.io/badge/IntelliJIDEA-000000.svg?style=for-the-badge&logo=intellij-idea&logoColor=white) </BR> </BR>

**WIRE_FRAME** </BR>

![Figma](https://img.shields.io/badge/figma-%23F24E1E.svg?style=for-the-badge&logo=figma&logoColor=white)  </BR>



<BR/><BR/>

---
<BR/>

### 👀 IA (Information Architecture) & Wire Frame

<BR/>



[IA 링크](https://gitmind.com/app/docs/fjm0xdsb)  <br>
[wire frame 링크](https://www.figma.com/proto/HyJTKOmrgnTOPXabQGGvZf/DevMate-WF?node-id=0-1&t=Cn70nTap1sznKDgZ-1)
<br>

<details>
	<summary>IA 이미지</summary>
<img width="794" height="880" alt="제목없음" src="https://github.com/user-attachments/assets/c76a6105-f303-4ab5-a5a1-3b7ceb92ed44"/> 
 
 <br>
	
</details>


 
  <br>

<BR/>




---

<BR/>

### 🧒 API

[API 명세서1](https://www.notion.so/API-256c1d551b838048ac6cd561b7c18b1e) <br>

[API 명세서2](https://www.notion.so/269c1d551b8380ed897cd7c7f05fd116?source=copy_link)
</br>

<details>
	<summary>요청 예시</summary>

	
		REQUEST BODY
		
		POST /login/basic
		
		{
		    "nickname": "bruceLee",
		    "regions": "SEOUL",
		    "skillLevel": "BEGINNER"
		}
		
		
		
		POST /login/detail
		
		{
		    "preferredAtmosphere": "RELAXED",
		    "collaborateStyle": "HYBRID",
		    "position": "BACKEND"
		}
		
		
		POST /login/stack
		
		[
		    {
		        "stackName": "Java",
		        "stackType": "LANGUAGE"
		    },
		     {
		        "stackName": "Java",
		        "stackType": "FRAMEWORK"
		    },
		     {
		        "stackName": "Java",
		        "stackType": "DEPLOY"
		    },
		     {
		        "stackName": "Java",
		        "stackType": "DATABASE"
		    }
		]
		
		
		PATCH /main/my-page
		
		{
		    "nickname": "SUI",
		    "intro": "인생힘들다",
		    "regions": "SEOUL",
		    "skillLevel": "BEGINNER",
		    "collaborateStyle": "HYBRID",
		    "position": "BACKEND",
		    "stackSetUpDtos": [
		        {
		            "stackName": "Python",
		            "stackType": "LANGUAGE"
		        },
		        {
		            "stackName": "Spring",
		            "stackType": "FRAMEWORK"
		        },
		        {
				        "stackName": "Spring",
		            "stackType": "FRAMEWORK"
		        },
		        {
				        "stackName": "Spring",
		            "stackType": "FRAMEWORK"
		        }
		    ]
		}
		
		POST /main/new-project
		
		{
		    "title": "devmate", > 프로젝트 이름
		    "shortDescription": "마음 맞는 개발자끼리 어쩌고", > 짧은 소개글
		    "startDate": "2025-09-09", > 프로젝트 시작일
		    "endDate": "2025-10-01", > 프로젝트 종료일
		    "collaborateStyle": "HYBRID", > 개발 유형 (혼합, 온, 오프라인)
		    "preferredRegion": "SEOUL", > 선호 지역
		    "projectLevel": "BEGINNER", > 개발 실력
		    "backendMembers": 3, > 백엔드 총원
		    "currentBackend": 1, > 현재원
		    "frontendMembers": 2,
		    "currentFrontend": 2,
		    "designMembers": 1,
		    "currentDesign": 1,
		    "pmMembers": 1,
		    "currentPm": 1
		}
		
		POST /main/projects
		
		{
		    "page": 0,
		    "regions": "SEOUL",
		    "preferredAtmosphere": "RELAXED",
		    "skillLevel": null,
		    "projectStatus": "RECRUITING"
		}
		
		POST /main/apply/1?position=BACKEND&content=잘할수있어요뽑아주세요
		
		
		POST /my-project/participation/1/docs
		
		
		{
		    "name": "로그인하기",
		    "method": "GET",
		    "path": "/main/login",
		    "responseExample": "{ content: [], totalCount: 0}",
		    "parameter": "{ content: [], totalCount: 0}"
		}
		
		PATCH /my-project/participation/1/docs/1
		
		{
		    "name": null,
		    "method": "POST",
		    "path": "/main/login/",
		    "responseExample": null,
		    "parameter": null
		}
		
		
		
		POST /my-project/participation/1/todoLists
		
		{
		    "title": "니맘대로해",
		    "position": "BACKEND",
		    "content": "채팅테스트하고 원리 파악하기 그리고 배포 완료하고 문서정리 자동화까지",
		    "priority": "HIGH",
		    "startDate": "2025-09-09",
		    "endDate": "2025-09-09",
		    "done": false
		}
		
		
		
		
		PATCH /my-project/participation/1/todoLists/1
		
		{
		    "title": "곧이야",
		    "position": null,
		    "content": "채팅테스트하고 원리 파악하기 그리고 배포 완료하고 문서정리 자동화까지다잘해낼거다",
		    "priority": null,
		    "startDate": null,
		    "endDate": null,
		    "done": false
		}
		
		
		GET /my-project/completed
		
		
		
		
		POST /my-project/completed/1/review
		
		{
		    "star": 5,
		    "content": "내 인생 가장 열심히 한 프로젝트, 아쉬움이 많지만 앞으로 더 잘할거니께"
		}


	
</details>



<details>
	<summary>응답 예시</summary>

  		RESPONSE BODY

 
			GET /login/basic
   
			GET /main/my-page
			
			{
			    "name": "이성일",
			    "email": "lsimma7@gmail.com",
			    "nickname": "bruceLee",
			    "intro": null,
			    "region": "SEOUL",
			    "skillLevel": "BEGINNER",
			    "popularity": null,
			    "preferredAtmosphere": "RELAXED",
			    "collaborateStyle": "HYBRID",
			    "position": "BACKEND",
			    "stackResponseDtos": [
			        {
			            "stackType": "LANGUAGE",
			            "stackName": "Java"
			        }
			    ]
			}
			
			
			POST /main/my-page?nickname=
			{
			    "available": true
			}
			
			
			GET /main?page=0
			
			{
			    "pageList": {
			        "content": [
			            {
			                "projectId": 1,
			                "title": "devmate",
			                "shortDescription": "마음 맞는 개발자끼리 어쩌고",
			                "recruitSize": 7,
			                "currentSize": 5,
			                "startDate": "2025-09-09",
			                "endDate": "2025-10-01",
			                "collaborateStyle": "HYBRID",
			                "preferredRegion": "SEOUL",
			                "projectLevel": "BEGINNER",
			                "projectStatus": "RECRUITING",
			                "backendMembers": 3,
			                "currentBackend": 1,
			                "frontendMembers": 2,
			                "currentFrontend": 2,
			                "designMembers": 1,
			                "currentDesign": 1,
			                "pmMembers": 1,
			                "currentPm": 1
			            }
			        ],
			        "totalCount": 1
			    },
			    "needNotify": false
			}
			
			POST /main/projects
			
			{
			    "content": [
			        {
			            "projectId": 102,
			            "title": "testProject",
			            "shortDescription": "진짜 힘들어",
			            "recruitSize": 7,
			            "currentSize": 5,
			            "startDate": "2025-09-09",
			            "endDate": "2025-10-01",
			            "collaborateStyle": "HYBRID",
			            "preferredRegion": "SEOUL",
			            "projectLevel": "BEGINNER",
			            "projectStatus": "RECRUITING",
			            "backendMembers": 3,
			            "currentBackend": 1,
			            "frontendMembers": 2,
			            "currentFrontend": 2,
			            "designMembers": 1,
			            "currentDesign": 1,
			            "pmMembers": 1,
			            "currentPm": 1
			        },
			        {
			            "projectId": 1,
			            "title": "devmate",
			            "shortDescription": "마음 맞는 개발자끼리 어쩌고",
			            "recruitSize": 7,
			            "currentSize": 5,
			            "startDate": "2025-09-09",
			            "endDate": "2025-10-01",
			            "collaborateStyle": "HYBRID",
			            "preferredRegion": "SEOUL",
			            "projectLevel": "BEGINNER",
			            "projectStatus": "RECRUITING",
			            "backendMembers": 3,
			            "currentBackend": 1,
			            "frontendMembers": 2,
			            "currentFrontend": 2,
			            "designMembers": 1,
			            "currentDesign": 1,
			            "pmMembers": 1,
			            "currentPm": 1
			        }
			    ],
			    "totalCount": 2
			}
			
			GET /main/notifications
			
			{
			    "content": [
			        {
			            "notificationType": "APPLICATION_SUBMITTED",
			            "content": "프로젝트devmate에 지원 완료!",
			            "createdAt": "2025-09-08T18:49:07.684343Z"
			        }
			    ],
			    "totalCount": 1
			}
			
			GET /main/notifications
			
			{
			    "content": [
			        {
			            "notificationType": "APPLICATION_SUBMITTED",
			            "content": "프로젝트devmate에 지원자: siriusGITHUB-a44d3e24가 포지션: BACKEND으로 지원하였습니다!",
			            "createdAt": "2025-09-08T18:49:07.688343Z"
			        }
			    ],
			    "totalCount": 1
			}
			
			
			GET /main/notifications
			
			{
			    "content": [
			        {
			            "notificationType": "APPLICATION_ACCEPTED",
			            "content": "프로젝트devmate 에 참가 승인 되었습니다",
			            "createdAt": "2025-09-08T19:09:24.461847Z"
			        }
			    ],
			    "totalCount": 1
			}
			
			GET /my-project/recruiting
			
			{
			    "content": [
			        {
			            "ProjectId": 102,
			            "title": "testProject",
			            "recruitSize": 7,
			            "currentSize": 5,
			            "backendMembers": 3,
			            "currentBackend": 1,
			            "frontendMembers": 2,
			            "currentFrontend": 2,
			            "designMembers": 1,
			            "currentDesign": 1,
			            "pmMembers": 1,
			            "currentPm": 1,
			            "projectStatus": "RECRUITING"
			        }
			    ],
			    "totalCount": 1
			}
			
			GET /my-project/recruiting/1/applications
			
			{
			    "content": [
			        {
					        "applicationId": 1,
			            "nickname": "siriusGITHUB-a44d3e24",
			            "applyPosition": "BACKEND",
			            "content": "잘할수있어요뽑아주세요",
			            "applicationStatus": "STANDBY"
			        }
			    ],
			    "totalCount": 1
			}
			
			PATCH /my-project/recruiting/1/applications/1?accept=true
			
			200 OK
			
			GET /my-project/applied-project
			
			{
			    "content": [
			        {
			            "id": 1,
			            "title": "devmate",
			            "applicationStatus": "APPROVAL",
			            "content": "잘할수있어요뽑아주세요"
			        }
			    ],
			    "totalCount": 1
			}
			
			
			
			GET /my-project/recruiting/1/start-project
			
			200 OK
			
			
			
			
			GET /my-project/participation
			
			{
			    "content": [
			        {
			            "projectId": 1,
			            "title": "devmate",
			            "shortDescription": "마음 맞는 개발자끼리 어쩌고",
			            "projectStatus": "IN_PROGRESS"
			        }
			    ],
			    "totalCount": 1
			}
			
			
			GET /my-project/participation/1/docs
			
			[
					{
			
			        docId: 1
			        projectTitle: "유영이"
			        name : "멋있어"
			        method: "GET"
			        path: "/my-project/participation"
			        responseExample: "SDKFJSLDFK"
			        parameter: "ASD;FKAJKFDK"
			
					}
			]
			
			POST /my-project/participation/1/docs
			
			200 OK
			
			
			PATCH /my-project/participation/1/docs/1
			
			204 NO_CONTENT
			
			
			DELETE /my-project/participation/1/docs/2
			
			204 NO_CONTENT
			
			
			GET /my-project/participation/{projectId}/todoLists 
			[
					{
							toDoListId: 1
			        projectTitle: "EC2"
			        title: "투두리스트아이디"
			        position: "BACKEND"
			        content: "내일까지 ㅇㅇ할것"
			        priority: "HIGH"
			        startDate: "2025-09-10"
			        endDate: "2025-09-11"
			        isDone: false
			        updatedAt: "2025-09-10-12:00:00"
			
					},
							{
							toDoListId: 1
			        projectTitle: "EC2"
			        title: "투두리스트아이디"
			        position: "BACKEND"
			        content: "내일까지 ㅇㅇ할것"
			        priority: "HIGH"
			        startDate: "2025-09-10"
			        endDate: "2025-09-11"
			        isDone: false
			        updatedAt: "2025-09-10-12:00:00"
			
					}
			
			
			]
			POST /my-project/participation/1/todoLists
			
			200 OK
			
			
			PATCH /my-project/participation/1/todoLists/1
			
			204 NO_CONTENT
			
			
			GET /my-project/participation/1/complete
			
			200 OK
			
			
			GET  /my-project/completed
			
			{
			    "content": [
			        {
			            "projectId": 1,
			            "title": "devmate",
			            "shortDescription": "마음 맞는 개발자끼리 어쩌고",
			            "projectStatus": "COMPLETED"
			        }
			    ],
			    "totalCount": 1
			}
			
			
			POST /my-project/completed/1/review
			
			200 OK
			
			
			GET /my-project/completed/1/review
			
			{
			    "content": [
			        {
			            "projectStar": 5,
			            "content": "내 인생 가장 열심히 한 프로젝트, 아쉬움이 많지만 앞으로 더 잘할거니께"
			        }
			    ],
			    "totalCount": 1
			}
			
			
			GET /api/chat/channels/{channelId}/messages
			
			
			(
			        id,
			        channelId,
			        senderUserId,
			        messageType, // "TEXT"/"FILE"/"IMAGE"/"SYSTEM" 등
			        content,
			        createdAt,
			        attachments : {
					        id,
			            url,
			            filename,
			            contentType,
			            storageSize
			        }
			) 

</details>

<BR/><BR/>

---

<BR/><BR/>
### 👀 ERD (Entity Relation Diagram) / 테이블 명세서

<BR/><BR/><BR/>


<details>
  <summary> 테이블 명세서 </summary>
    application <br/>
<img width="505" height="199" alt="image" src="https://github.com/user-attachments/assets/e91f2fbe-9cfe-4bd6-96ab-ba669f1bec64" /> </br>
chat_attachment <br/>

<img width="433" height="177" alt="image" src="https://github.com/user-attachments/assets/d9e8282c-b6e3-49e1-bf7a-dfce2eca108f" /> </br>

chat_channel <br/>
<img width="433" height="155" alt="image" src="https://github.com/user-attachments/assets/be9564a7-7627-4c71-8d72-52ab9685a372" /> <br/>

chat_membership <br/>
<img width="433" height="111" alt="image" src="https://github.com/user-attachments/assets/7d76b235-b799-45a0-9608-a090d5cc3398" /> <br/>

chat_message <br/>

<img width="433" height="177" alt="image" src="https://github.com/user-attachments/assets/d1e7ae96-3b65-4fc5-a406-dc03700a1d67" /> <br/>

doc <br/>

<img width="433" height="221" alt="image" src="https://github.com/user-attachments/assets/3b6fce87-e271-4a24-970b-af37349a2386" /> <br/>

notification </br>
	
<img width="433" height="199" alt="image" src="https://github.com/user-attachments/assets/e70c23c0-606c-4d75-9d55-e5aa9f802d37" /> <br/>

membership </br>
<img width="433" height="177" alt="image" src="https://github.com/user-attachments/assets/c0f3e93e-8317-4b7e-a071-bf5b0cd999ca" /> <br/>


review </br>
<img width="433" height="133" alt="image" src="https://github.com/user-attachments/assets/c9ea3540-bfd5-4a3c-8d74-ac25f9eefcbf" /> <br/>

stack </br>

<img width="433" height="111" alt="image" src="https://github.com/user-attachments/assets/34cdfdb6-3fa6-47c7-ba89-168af35c7e9b" /> <br/>

todolist </br>

<img width="433" height="265" alt="image" src="https://github.com/user-attachments/assets/6dc7896c-fcac-4d57-b388-214526b0680b" /> <br/>

project </br>
<img width="433" height="485" alt="image" src="https://github.com/user-attachments/assets/3e4a7c76-f742-4d92-89ce-22ae74a5ee41" /> </br>

users </br>
<img width="433" height="397" alt="image" src="https://github.com/user-attachments/assets/d3ccd588-6bd1-4fce-baea-2529f7667f64" /> <br/>

</details>

<BR/>

<details>
	<summary>ERD</summary>
	
<img width="1342" height="834" alt="image" src="https://github.com/user-attachments/assets/bbd31ed5-0536-48cf-a447-5708cd027550" />
 	
</details>

<BR/><BR/>


### 프로젝트 자료 질의응답

프로젝트 참여자는 `POST /my-project/participation/{projectId}/knowledge/answer`에 `{"query":"프로젝트의 시설 목록 API가 있나요?"}`를 보낼 수 있습니다. 응답의 `mode`는 근거 기반 답변(`GROUNDED`), 자료 발췌(`EXCERPTS`), 근거 부족 안내(`GUIDANCE`)를 구분합니다.

실제 답변 생성을 켜려면 백엔드 실행 환경에 `DEVMATE_RAG_GENERATION_ENABLED=true`와 `OPENAI_API_KEY`를 설정합니다. `DEVMATE_RAG_MODEL`로 모델을 바꿀 수 있으며 기본값은 `gpt-4o-mini`입니다. 활성화하면 질의와 검색된 프로젝트 자료의 일부가 OpenAI에 전송됩니다.

#### 선택적 벡터 검색과 평가

DB에서 `scripts/db/enable-pgvector.sql`을 한 번 적용하고 백엔드 실행 환경에 `DEVMATE_RAG_VECTOR_ENABLED=true`를 설정하면 pgvector 검색과 RRF를 적용합니다. BM25 결과가 없는 질문도 의미 검색을 수행합니다. 기본 청크는 1,200자, 겹침은 120자이며 환경변수 DEVMATE_RAG_CHUNK_SIZE와 DEVMATE_RAG_CHUNK_OVERLAP으로 변경할 수 있습니다. 프로젝트별 문서 벡터를 PostgreSQL에 저장해 재사용합니다. 처음 검색하거나 문서 내용이 바뀌면 문서를 임베딩하고 질문은 검색마다 임베딩합니다.

루트 `.env`에 Spring의 점 표기 속성이 있다면 Compose를 호출하기 전에 PowerShell에서 `$env:COMPOSE_DISABLE_ENV_FILE = '1'`로 Compose 자동 로딩을 끕니다. Spring Boot는 별도로 `SPRING_CONFIG_IMPORT`를 사용합니다.

합성 평가 클래스 `ProjectRetrievalEvaluationTest`는 기본 빌드에서 원격 OpenAI 호출을 하지 않습니다. 평가하려면 검증용 PostgreSQL 데이터소스와 pgvector, 모델 설정을 지정하고 `DEVMATE_RUN_RAG_EVALUATION=true`에서 `mvn test -Dtest=ProjectRetrievalEvaluationTest`을 실행합니다.

### Vue 프론트엔드

Vue SPA는 별도 저장소 DevMate-frontend에서 관리합니다. 개발 환경에서는 같은 상위 폴더의 `DevMate-frontend`에서 `npm ci`와 `npm run dev`를 실행합니다. 별도 호스트에 배포할 경우 백엔드의 `DEVMATE_FRONTEND_ALLOWED_ORIGINS`에 프론트엔드 Origin을 등록합니다. 여러 Origin에는 쉼표를 사용합니다.

### PostgreSQL 스키마 적용

신규 DB에서는 애플리케이션 시작 시 Flyway가 테이블과 시퀀스를 생성합니다. 기존 DevMate 스키마가 있고 Flyway 이력 테이블이 없는 DB는 백업과 스키마를 확인한 뒤, 첫 기동에서만 `DEVMATE_FLYWAY_BASELINE_EXISTING=true`로 실행합니다. 이 옵션은 기존 스키마를 버전 1로 등록하고 본문 변환과 알림 유형 열 확장을 적용합니다.

pgvector는 선택 기능입니다. 벡터 검색을 사용하는 DB에는 `scripts/db/enable-pgvector.sql`을 별도로 적용합니다.

프로젝트 참여자는 협업 화면의 **프로젝트 자료**에서 개요·목표, 요구사항, WBS, 회의록, 진행 기록, 지침을 관리할 수 있습니다. 긴 본문은 일부 구간이 겹치는 청크로 나뉘며, 답변에는 자료 제목과 청크 번호가 표시됩니다.

[답변 품질과 청크 정책 비교](docs/RAG_EVALUATION.md)
