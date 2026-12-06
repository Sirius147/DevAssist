package com.sirius.DevMate;

import com.sirius.DevMate.controller.dto.request.NewDocRequestDto;
import com.sirius.DevMate.controller.dto.request.NewProjectDto;
import com.sirius.DevMate.controller.dto.request.PageRequestDto;
import com.sirius.DevMate.service.project.ProjectService;
import com.sirius.DevMate.controller.dto.request.NewToDoListRequestDto;
import com.sirius.DevMate.controller.dto.request.UpdateTodoListRequestDto;
import com.sirius.DevMate.controller.dto.response.TodoListDto;
import com.sirius.DevMate.domain.common.project.Priority;
import com.sirius.DevMate.repository.project.ProjectTodoMapper;
import com.sirius.DevMate.controller.dto.request.ProjectSearchRequestDto;
import com.sirius.DevMate.controller.dto.request.ReviewContentDto;
import com.sirius.DevMate.domain.common.project.ApplicationStatus;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.join.Application;
import com.sirius.DevMate.domain.join.Membership;
import com.sirius.DevMate.domain.common.project.MembershipRole;
import com.sirius.DevMate.domain.common.project.MembershipStatus;
import com.sirius.DevMate.service.join.ApplicationService;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import com.sirius.DevMate.repository.join.ApplicationHistoryMapper;
import com.sirius.DevMate.repository.project.ProjectReviewMapper;
import com.sirius.DevMate.repository.project.ProjectSearchMapper;
import java.time.LocalDate;
import com.sirius.DevMate.controller.dto.request.UpdateDocRequestDto;
import com.sirius.DevMate.domain.common.project.CollaborateStyle;
import com.sirius.DevMate.domain.common.project.ProjectStatus;
import com.sirius.DevMate.domain.common.project.RequestMethod;
import com.sirius.DevMate.domain.common.sys.NotificationType;
import com.sirius.DevMate.domain.common.user.Regions;
import com.sirius.DevMate.domain.common.user.SkillLevel;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.repository.project.ProjectDocumentMapper;
import com.sirius.DevMate.domain.common.sys.OAuth2Provider;
import com.sirius.DevMate.domain.user.User;
import com.sirius.DevMate.repository.user.NotificationInboxMapper;
import com.sirius.DevMate.domain.common.user.StackType;
import com.sirius.DevMate.repository.user.StackRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DevMateApplicationTests {
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void startsWithAnAccessibleTestDataSource() {
        assertThat(jdbc.queryForObject("select 1", Integer.class)).isEqualTo(1);
    }

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private NotificationInboxMapper inbox;

    @Autowired
    private StackRepository stacks;

    @Test
    @Transactional
    void stackWritesKeepLegacyDuplicatesAndSkipRepeatedNames() {
        User owner = User.builder().provider(OAuth2Provider.GITHUB)
                .providerId("stack-fixture").role("USER").build();
        entityManager.persist(owner);
        entityManager.flush();

        long userId = owner.getUserId();
        stacks.lockOwner(userId);
        stacks.insert(userId, StackType.LANGUAGE, "Java");
        stacks.insert(userId, StackType.LANGUAGE, "Kotlin");
        stacks.insert(userId, StackType.LANGUAGE, "Kotlin");
        assertThat(stacks.updateFirst(userId, StackType.LANGUAGE, "Kotlin")).isZero();
        assertThat(stacks.updateFirst(userId, StackType.LANGUAGE, "Scala")).isOne();
        assertThat(stacks.findByUser(userId)).extracting(row -> row.stackName()).containsExactly("Scala", "Kotlin");
        assertThat(stacks.findByUser(userId + 1)).isEmpty();
    }

    @Test
    @Transactional
    void mybatisReadsAndMarksOnlyTheOwnersUnreadNotification() {
        User owner = User.builder().provider(OAuth2Provider.GITHUB)
                .providerId("inbox-fixture").role("USER").build();
        entityManager.persist(owner);
        entityManager.flush();

        long ownerId = owner.getUserId();
        inbox.insert(ownerId, NotificationType.PROJECT_START, "Project started");
        assertThat(inbox.hasUnread(ownerId)).isTrue();
        assertThat(inbox.lockUnread(ownerId)).singleElement().satisfies(row -> {
            assertThat(row.type()).isEqualTo(NotificationType.PROJECT_START);
            assertThat(row.content()).isEqualTo("Project started");
            assertThat(row.createdAt()).isNotNull();
            inbox.markRead(ownerId + 1, row.id());
            assertThat(inbox.hasUnread(ownerId)).isTrue();
            inbox.markRead(ownerId, row.id());
        });
        assertThat(inbox.hasUnread(ownerId)).isFalse();
    }

    @Autowired
    private ProjectDocumentMapper documents;

    @Test
    @Transactional
    void projectDocumentCrudKeepsOtherProjectsOutOfScope() {
        Project project = persistProject();
        long projectId = project.getProjectId();
        documents.create(projectId, new NewDocRequestDto("목록", RequestMethod.GET, "/items", "{\"ok\":true}", null));
        var doc = documents.list(projectId).getFirst();
        assertThat(doc.projectTitle()).isEqualTo("API fixture");
        assertThat(doc.responseExample()).isEqualTo("{\"ok\":true}");

        var patch = new UpdateDocRequestDto("항목", null, null, null, null);
        assertThat(documents.update(projectId + 1, doc.docId(), patch)).isZero();
        assertThat(documents.delete(projectId + 1, doc.docId())).isZero();
        assertThat(documents.update(projectId, doc.docId(), patch)).isEqualTo(1);
        assertThat(documents.list(projectId)).singleElement().satisfies(updated -> {
            assertThat(updated.name()).isEqualTo("항목");
            assertThat(updated.path()).isEqualTo("/items");
        });
        assertThat(documents.delete(projectId, doc.docId())).isEqualTo(1);
        assertThat(documents.list(projectId)).isEmpty();
    }

    @Autowired
    private ProjectTodoMapper todos;

    @Test
    @Transactional
    void todoCrudSortsByPriorityAndDueDateAndLimitsWritesToTheProject() {
        long projectId = persistProject().getProjectId();
        LocalDate due = LocalDate.of(2026, 12, 10);
        todos.create(projectId, new NewToDoListRequestDto("low", null, null, Priority.LOW, null, due, null));
        todos.create(projectId, new NewToDoListRequestDto("undated", null, null, Priority.HIGH, null, null, null));
        todos.create(projectId, new NewToDoListRequestDto("high", null, null, Priority.HIGH, null, due, true));

        var tasks = todos.list(projectId);
        assertThat(tasks).extracting(TodoListDto::title).containsExactly("high", "undated", "low");
        var task = tasks.getFirst();
        assertThat(task.isDone()).isTrue();
        assertThat(tasks.get(1).isDone()).isFalse();

        long todoId = task.toDoListId();
        var patch = new UpdateTodoListRequestDto("updated", null, null, null, null, null, false);
        assertThat(todos.update(projectId + 1, todoId, patch)).isZero();
        assertThat(todos.delete(projectId + 1, todoId)).isZero();
        assertThat(todos.update(projectId, todoId, patch)).isEqualTo(1);
        assertThat(todos.list(projectId).getFirst().isDone()).isFalse();
        assertThat(todos.delete(projectId, todoId)).isEqualTo(1);
        assertThat(todos.list(projectId)).extracting(TodoListDto::title).containsExactly("undated", "low");
    }

    private Project persistProject() {
        Project project = Project.builder().title("API fixture").shortDescription("API fixture")
                .recruitSize(2).currentSize(1).collaborateStyle(CollaborateStyle.HYBRID)
                .preferredRegion(Regions.SEOUL).projectLevel(SkillLevel.BEGINNER)
                .projectStatus(ProjectStatus.IN_PROGRESS).backendMembers(1).currentBackend(1)
                .frontendMembers(1).currentFrontend(0).designMembers(0).currentDesign(0)
                .pmMembers(0).currentPm(0).build();
        entityManager.persist(project);
        entityManager.flush();

        return project;
    }

    @Autowired
    private ProjectReviewMapper reviews;

    @Autowired
    private ProjectSearchMapper projectSearch;

    @Autowired
    private ApplicationHistoryMapper applications;

    @Test
    @Transactional
    void recruitmentFiltersCountAllMatchesAndApplicationHistoryIsUserScoped() {
        Project project = persistProject();
        persistProject();
        User user = User.builder().provider(OAuth2Provider.GITHUB).providerId("candidate")
                .role("USER").build();
        entityManager.persist(user);
        entityManager.persist(Application.builder().user(user).project(project).applyPosition(Position.BACKEND)
                .applicationStatus(ApplicationStatus.STANDBY).content("함께 개발하고 싶습니다.").build());
        entityManager.flush();

        var filters = new ProjectSearchRequestDto(0, Regions.SEOUL, CollaborateStyle.HYBRID,
                SkillLevel.BEGINNER, ProjectStatus.IN_PROGRESS);
        assertThat(projectSearch.count(filters)).isEqualTo(2);
        assertThat(projectSearch.search(filters, 1, 1)).singleElement()
                .satisfies(item -> assertThat(item.title()).isEqualTo("API fixture"));
        assertThat(applications.listByUser(user.getUserId())).singleElement()
                .satisfies(item -> assertThat(item.content()).isEqualTo("함께 개발하고 싶습니다."));
        assertThat(applications.listByUser(user.getUserId() + 1)).isEmpty();

        var review = new ReviewContentDto(5, "협업 경험이 좋았습니다.");
        assertThat(reviews.create(project.getProjectId(), user.getUserId(), review)).isEqualTo(1);
        assertThat(reviews.create(project.getProjectId(), user.getUserId(), review)).isZero();
        assertThat(reviews.list(project.getProjectId())).singleElement()
                .satisfies(item -> assertThat(item.content()).isEqualTo(review.content()));
    }

    @Autowired
    private ApplicationService applicationService;

    @Test
    @Transactional
    void applicantCanSubmitAndCancelAndLeaderApprovalStartsFilledProject() {
        Project project = persistProject();
        project.changeProjectStatus(ProjectStatus.RECRUITING);
        User leader = User.builder().provider(OAuth2Provider.GITHUB).providerId("application-leader")
                .role("USER").build();
        User applicant = User.builder().provider(OAuth2Provider.GITHUB).providerId("application-candidate")
                .role("USER").build();
        entityManager.persist(leader);
        entityManager.persist(applicant);
        Membership leadership = Membership.builder().user(leader).project(project)
                .membershipRole(MembershipRole.LEADER).membershipStatus(MembershipStatus.PARTICIPATION).build();
        entityManager.persist(leadership);
        project.getMemberships().add(leadership);
        entityManager.flush();

        long projectId = project.getProjectId();
        try {
            authenticate(applicant);
            applicationService.newApplication(projectId, Position.FRONTEND, "First submission");
            long cancelled = applications.listByUser(applicant.getUserId()).getFirst().id();
            applicationService.deleteApplicationByApplicationId(cancelled);
            assertThat(applications.listByUser(applicant.getUserId())).isEmpty();

            applicationService.newApplication(projectId, Position.FRONTEND, "Second submission");
            long pending = applications.listByUser(applicant.getUserId()).getFirst().id();
            org.assertj.core.api.Assertions.assertThatThrownBy(
                    () -> applicationService.processApplication(projectId, pending, true))
                    .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);

            authenticate(leader);
            applicationService.processApplication(projectId, pending, true);
            assertThat(jdbc.queryForObject("SELECT project_status FROM project WHERE project_id = ?", String.class, projectId))
                    .isEqualTo("IN_PROGRESS");
            assertThat(jdbc.queryForObject("SELECT current_size FROM project WHERE project_id = ?", Integer.class, projectId))
                    .isEqualTo(2);
            assertThat(jdbc.queryForObject("SELECT current_frontend FROM project WHERE project_id = ?", Integer.class, projectId))
                    .isEqualTo(1);
            assertThat(applications.listByUser(applicant.getUserId()).getFirst().applicationStatus())
                    .isEqualTo(ApplicationStatus.APPROVAL);
            assertThat(jdbc.queryForList("SELECT membership_status FROM membership WHERE project_id = ?", String.class, projectId))
                    .containsExactly("PARTICIPATION", "PARTICIPATION");
            assertThat(inbox.lockUnread(applicant.getUserId()).stream()
                    .filter(note -> note.type() == NotificationType.PROJECT_START)).hasSize(1);
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> projectService.startProjectAsLeader(projectId))
                    .isInstanceOf(org.springframework.web.server.ResponseStatusException.class);
            assertThat(inbox.lockUnread(applicant.getUserId()).stream()
                    .filter(note -> note.type() == NotificationType.PROJECT_START)).hasSize(1);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @Transactional
    void manualStartAndCompletionKeepDroppedMembersOutOfTheProject() {
        Project project = persistProject();
        project.changeProjectStatus(ProjectStatus.RECRUITING);
        User leader = User.builder().provider(OAuth2Provider.GITHUB)
                .providerId("manual-start-leader").role("USER").build();
        User dropped = User.builder().provider(OAuth2Provider.GITHUB)
                .providerId("manual-start-dropped").role("USER").build();
        entityManager.persist(leader);
        entityManager.persist(dropped);
        Membership leadership = Membership.builder().user(leader).project(project)
                .membershipRole(MembershipRole.LEADER).membershipStatus(MembershipStatus.PARTICIPATION).build();
        entityManager.persist(leadership);
        project.getMemberships().add(leadership);
        entityManager.persist(Membership.builder().user(dropped).project(project)
                .membershipRole(MembershipRole.MEMBER).membershipStatus(MembershipStatus.DROP).build());
        entityManager.flush();

        long projectId = project.getProjectId();
        try {
            authenticate(leader);
            projectService.startProjectAsLeader(projectId);
            projectService.completeProject(projectId);

            assertThat(jdbc.queryForObject("SELECT project_status FROM project WHERE project_id = ?", String.class, projectId))
                    .isEqualTo("COMPLETED");
            assertThat(jdbc.queryForObject("SELECT membership_status FROM membership WHERE project_id = ? AND user_id = ?",
                    String.class, projectId, dropped.getUserId())).isEqualTo("DROP");
            assertThat(inbox.lockUnread(dropped.getUserId())).isEmpty();
            assertThat(inbox.lockUnread(leader.getUserId())).extracting(note -> note.type())
                    .containsExactly(NotificationType.PROJECT_START);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private void authenticate(User user) {
        Jwt jwt = Jwt.withTokenValue("application-test").header("alg", "none")
                .subject(user.getUserId().toString()).build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(jwt, java.util.List.of()));
    }

    @Autowired
    private ProjectService projectService;

    @Test
    @Transactional
    void registrationCreatesProjectAndLeaderMembershipAndAppearsInBasicList() {
        User leader = User.builder().provider(OAuth2Provider.GITHUB).providerId("registration-leader")
                .role("USER").build();
        entityManager.persist(leader);
        entityManager.flush();

        try {
            authenticate(leader);
            projectService.newProject(new NewProjectDto("새 프로젝트", "프로젝트 등록 검증", null, null,
                    CollaborateStyle.HYBRID, Regions.SEOUL, SkillLevel.BEGINNER, 1, 1, 1, 0, 0, 0, 0, 0));
            entityManager.flush();

            var page = projectService.showAllProjects(new PageRequestDto(null, "title"));
            assertThat(page.totalCount()).isEqualTo(1);
            var item = page.content().getFirst();
            assertThat(item.title()).isEqualTo("새 프로젝트");
            assertThat(projectService.showRecruitingProjects().content()).singleElement()
                    .satisfies(led -> assertThat(led.ProjectId()).isEqualTo(item.projectId()));
            Project project = projectService.getProjectById(item.projectId());
            assertThat(project.getProjectStatus()).isEqualTo(ProjectStatus.RECRUITING);
            assertThat(project.getShortDescription()).isEqualTo("프로젝트 등록 검증");
            assertThat(jdbc.queryForList("""
                    SELECT membership_role FROM membership
                    WHERE project_id = ? AND user_id = ? AND membership_status = 'PARTICIPATION'
                    """, String.class, item.projectId(), leader.getUserId())).containsExactly("LEADER");
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Autowired
    private MockMvc http;

    @Test
    void swaggerDocumentsProtectedProjectEndpoints() throws Exception {
        http.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("DevMate API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.paths['/my-project/participation/{projectId}/docs'].post.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/my-project/recruiting/{projectId}/applications'].get").exists());
        http.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        http.perform(get("/my-project/participation/1/docs")).andExpect(status().isUnauthorized());
    }

    @Test
    void corsAllowsConfiguredFrontendAndRejectsUnknownOrigins() throws Exception {
        var preflight = org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/main/projects");
        http.perform(preflight.header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Access-Control-Allow-Origin", "http://localhost:5173"));
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options("/main/projects")
                        .header("Origin", "https://unlisted.example")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.sirius.DevMate.config.security.jwt.service.OAuthLoginExchange loginExchange;

    @Test
    void oauthExchangeReturnsAccessOnceAndDoesNotReturnRefreshToken() throws Exception {
        java.util.UUID code = java.util.UUID.randomUUID();
        org.mockito.Mockito.when(loginExchange.redeem(code)).thenReturn("fixture-access", (String) null);
        String body = "{\"code\":\"" + code + "\"}";
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/auth/exchange")
                        .contentType("application/json").content(body))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
                        .string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.access_token").value("fixture-access"))
                .andExpect(jsonPath("$.refresh_token").doesNotExist());
        http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/auth/exchange")
                        .contentType("application/json").content(body))
                .andExpect(status().isUnauthorized());
    }

    @Autowired
    private com.sirius.DevMate.service.rag.KnowledgeDocumentService knowledge;

    @Autowired
    private com.sirius.DevMate.service.rag.ProjectSourceService projectSources;

    @Test
    @Transactional
    @org.springframework.test.context.jdbc.Sql("/db/migration/V5__create_knowledge_documents.sql")
    void projectParticipantsCanManageAndSearchKnowledgeDocuments() {
        Project project = persistProject();
        User owner = User.builder().provider(OAuth2Provider.GITHUB).providerId("knowledge-owner").role("USER").build();
        User outsider = User.builder().provider(OAuth2Provider.GITHUB).providerId("knowledge-outsider").role("USER").build();
        entityManager.persist(owner);
        entityManager.persist(outsider);
        Membership membership = Membership.builder().user(owner).project(project)
                .membershipRole(MembershipRole.LEADER).membershipStatus(MembershipStatus.PARTICIPATION).build();
        entityManager.persist(membership);
        project.getMemberships().add(membership);
        entityManager.flush();

        long projectId = project.getProjectId();
        var document = new com.sirius.DevMate.controller.dto.request.KnowledgeDocumentRequest(
                com.sirius.DevMate.controller.dto.request.KnowledgeDocumentRequest.Category.WBS,
                "마일스톤 계획", "설명 ".repeat(450) + "서버 전환 일정을 검증합니다.");
        try {
            authenticate(outsider);
            org.assertj.core.api.Assertions.assertThatThrownBy(() -> knowledge.list(projectId))
                    .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
            authenticate(owner);
            knowledge.create(projectId, document);
            long docId = knowledge.list(projectId).getFirst().id();
            assertThat(projectSources.retrieve(projectId, "마일스톤 계획"))
                    .hasSizeGreaterThan(1)
                    .allMatch(source -> source.id().startsWith("document:" + docId + ":"));
            var changed = new com.sirius.DevMate.controller.dto.request.KnowledgeDocumentRequest(
                    document.category(), document.title(), "다음 단계는 데이터 정합성 점검입니다.");
            knowledge.update(projectId, docId, changed);
            assertThat(knowledge.list(projectId).getFirst().content()).isEqualTo(changed.content());
            knowledge.delete(projectId, docId);
            assertThat(knowledge.list(projectId)).isEmpty();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Autowired
    private com.sirius.DevMate.repository.join.MembershipProjectMapper memberProjects;

    @Test
    @Transactional
    void membershipProjectListsScopeRowsByCurrentUserAndProjectState() {
        Project active = persistProject();
        Project completed = persistProject();
        completed.completeProject();
        User member = User.builder().provider(OAuth2Provider.GITHUB).providerId("member-project-list")
                .role("USER").build();
        entityManager.persist(member);
        entityManager.persist(Membership.builder().user(member).project(active)
                .membershipRole(MembershipRole.LEADER).membershipStatus(MembershipStatus.PARTICIPATION).build());
        entityManager.persist(Membership.builder().user(member).project(completed)
                .membershipRole(MembershipRole.MEMBER).membershipStatus(MembershipStatus.PARTICIPATION).build());
        entityManager.flush();

        assertThat(memberProjects.participating(member.getUserId())).singleElement().satisfies(project -> {
            assertThat(project.projectId()).isEqualTo(active.getProjectId());
            assertThat(project.membershipRole()).isEqualTo(MembershipRole.LEADER);
        });
        assertThat(memberProjects.completed(member.getUserId())).singleElement()
                .satisfies(project -> assertThat(project.projectId()).isEqualTo(completed.getProjectId()));
        assertThat(memberProjects.participating(member.getUserId() + 1)).isEmpty();
    }
}
