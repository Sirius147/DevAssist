package com.sirius.DevMate;

import com.sirius.DevMate.config.security.oauth2.service.SocialUpsertService;
import com.sirius.DevMate.config.security.jwt.service.JwtTokenService;
import com.sirius.DevMate.controller.dto.request.UpdateProfileDto;
import com.sirius.DevMate.repository.user.UserRepository;
import com.sirius.DevMate.service.user.UserService;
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
import java.util.List;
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
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "info.build.revision=fixture-revision")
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
    private NotificationInboxMapper inbox;

    @Autowired
    private StackRepository stacks;

    @Autowired
    private SocialUpsertService socialAccounts;

    @Autowired
    private UserRepository users;

    @Autowired
    private UserService userService;

    @Test
    @Transactional
    void socialAccountProfileAndWithdrawalUsePersistedColumnValues() {
        socialAccounts.upsert(OAuth2Provider.GITHUB, "mapper-account", "mapper@example.test", "Mapper", null);
        User account = users.findByProviderAndProviderId(OAuth2Provider.GITHUB, "mapper-account").orElseThrow();
        socialAccounts.upsert(OAuth2Provider.GITHUB, "mapper-account", null, "Updated", null);
        assertThat(users.findById(account.getUserId()).orElseThrow().getEmail()).isEqualTo("mapper@example.test");

        try {
            authenticate(account);
            userService.setProfile(new UpdateProfileDto("mapper-nick", "profile", Regions.SEOUL, SkillLevel.BEGINNER,
                    CollaborateStyle.HYBRID, Position.BACKEND, List.of()));
            assertThat(userService.getMyPage().name()).isEqualTo("Updated");
            assertThat(userService.getMyPage().nickname()).isEqualTo("mapper-nick");
            assertThat(userService.getMyPage().position()).isEqualTo(Position.BACKEND);
            stacks.insert(account.getUserId(), StackType.LANGUAGE, "Java");
            inbox.insert(account.getUserId(), NotificationType.PROJECT_START, "Test");

            long projectId = persistProject().getProjectId();
            memberProjects.create(projectId, account.getUserId(), MembershipRole.MEMBER, MembershipStatus.PARTICIPATION);
            applications.submit(projectId, account.getUserId(), Position.BACKEND, "Test application");
            reviews.create(projectId, account.getUserId(), new ReviewContentDto(5, "Test review"));

            userService.withdrawal();
            assertThat(users.findById(account.getUserId())).isEmpty();
            assertThat(stacks.findByUser(account.getUserId())).isEmpty();
            assertThat(inbox.hasUnread(account.getUserId())).isFalse();
            assertThat(memberProjects.exists(projectId, account.getUserId())).isFalse();
            assertThat(applications.listByUser(account.getUserId())).isEmpty();
            assertThat(reviews.list(projectId)).isEmpty();
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    @Transactional
    void stackWritesKeepLegacyDuplicatesAndSkipRepeatedNames() {
        User owner = User.builder().provider(OAuth2Provider.GITHUB)
                .providerId("stack-fixture").role("USER").build();
        persistUser(owner);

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
        persistUser(owner);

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
        return persistProject(ProjectStatus.IN_PROGRESS);
    }

    private Project persistProject(ProjectStatus status) {
        long id = projectSearch.nextProjectId();
        projectSearch.create(id, new NewProjectDto("API fixture", "API fixture", null, null,
                CollaborateStyle.HYBRID, Regions.SEOUL, SkillLevel.BEGINNER, 1, 1, 1, 0, 0, 0, 0, 0), 2, 1);
        jdbc.update("UPDATE project SET project_status = ? WHERE project_id = ?", status.name(), id);
        return projectService.getProjectById(id);
    }

    private void persistUser(User user) {
        assertThat(users.insertSocialUser(user)).isEqualTo(1);
        user.setUserId(users.findByProviderAndProviderId(user.getProvider(), user.getProviderId()).orElseThrow().getUserId());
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
        persistUser(user);
        applications.submit(project.getProjectId(), user.getUserId(), Position.BACKEND, "함께 개발하고 싶습니다.");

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
    void applicantCanSubmitAndCancelAndLeaderApprovalStartsFilledProject() throws Exception {
        Project project = persistProject(ProjectStatus.RECRUITING);
        User leader = User.builder().provider(OAuth2Provider.GITHUB).providerId("application-leader")
                .role("USER").build();
        User applicant = User.builder().provider(OAuth2Provider.GITHUB).providerId("application-candidate")
                .role("USER").build();
        persistUser(leader);
        persistUser(applicant);
        memberProjects.create(project.getProjectId(), leader.getUserId(), MembershipRole.LEADER, MembershipStatus.PARTICIPATION);

        long projectId = project.getProjectId();
        try {
            String bearer = "Bearer " + tokens.issueAccessToken(applicant.getUserId(), "USER");
            http.perform(get("/main/apply/{projectId}", projectId).header("Authorization", bearer))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.openings.length()").value(1))
                    .andExpect(jsonPath("$.openings[0].position").value("FRONTEND"));
            http.perform(post("/main/apply/{projectId}", projectId).header("Authorization", bearer)
                            .param("position", "BACKEND").param("content", "Closed position"))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value("선택한 포지션은 모집이 마감됐습니다."));
            authenticate(applicant);
            applicationService.newApplication(projectId, Position.FRONTEND, "First submission");
            assertThat(applicationService.eligibility(projectId).openings()).isEmpty();
            long cancelled = applications.listByUser(applicant.getUserId()).getFirst().id();
            applicationService.deleteApplicationByApplicationId(cancelled);
            assertThat(applications.listByUser(applicant.getUserId())).isEmpty();

            applicationService.newApplication(projectId, Position.FRONTEND, "Second submission");
            long pending = applications.listByUser(applicant.getUserId()).getFirst().id();
            org.assertj.core.api.Assertions.assertThatThrownBy(
                    () -> applicationService.processApplication(projectId, pending, true))
                    .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);

            authenticate(leader);
            assertThat(applicationService.eligibility(projectId).reason()).isEqualTo("이미 이 프로젝트의 리더 또는 멤버입니다.");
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
        Project project = persistProject(ProjectStatus.RECRUITING);
        User leader = User.builder().provider(OAuth2Provider.GITHUB)
                .providerId("manual-start-leader").role("USER").build();
        User dropped = User.builder().provider(OAuth2Provider.GITHUB)
                .providerId("manual-start-dropped").role("USER").build();
        persistUser(leader);
        persistUser(dropped);
        memberProjects.create(project.getProjectId(), leader.getUserId(), MembershipRole.LEADER, MembershipStatus.PARTICIPATION);
        memberProjects.create(project.getProjectId(), dropped.getUserId(), MembershipRole.MEMBER, MembershipStatus.DROP);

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
        persistUser(leader);

        try {
            authenticate(leader);
            projectService.newProject(new NewProjectDto("새 프로젝트", "프로젝트 등록 검증", null, null,
                    CollaborateStyle.HYBRID, Regions.SEOUL, SkillLevel.BEGINNER, 1, 1, 1, 0, 0, 0, 0, 0));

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

    @Autowired
    private JwtTokenService tokens;

    @Test
    @Transactional
    void memberDirectoryMatchesOnlyUniqueExactEmailAndReturnsPublicFields() throws Exception {
        User member = directoryUser("directory-member", "Team.Member@example.test", "공유멤버");
        String bearer = "Bearer " + tokens.issueAccessToken(member.getUserId(), "USER");

        http.perform(post("/members/search").contentType("application/json")
                        .content("{\"email\":\"team.member@example.test\"}"))
                .andExpect(status().isUnauthorized());
        http.perform(get("/members/{userId}", member.getUserId()))
                .andExpect(status().isUnauthorized());
        http.perform(post("/members/search").header("Authorization", bearer).contentType("application/json")
                        .content("{\"email\":\" TEAM.MEMBER@EXAMPLE.TEST \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(member.getUserId()))
                .andExpect(jsonPath("$.nickname").value("공유멤버"))
                .andExpect(jsonPath("$.email").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.providerId").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.provider").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.role").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.name").doesNotHaveJsonPath());
        http.perform(get("/members/{userId}", member.getUserId()).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("공유멤버"))
                .andExpect(jsonPath("$.email").doesNotHaveJsonPath());
        http.perform(get("/members/{userId}", Long.MAX_VALUE).header("Authorization", bearer))
                .andExpect(status().isNotFound());
        http.perform(post("/members/search").header("Authorization", bearer).contentType("application/json")
                        .content("{\"email\":\"member@example.test\"}"))
                .andExpect(status().isNotFound());
        http.perform(post("/members/search").header("Authorization", bearer).contentType("application/json")
                        .content("{\"email\":\"team.member\"}"))
                .andExpect(status().isBadRequest());

        directoryUser("directory-ambiguous", "team.member@example.test", "동일주소");
        http.perform(post("/members/search").header("Authorization", bearer).contentType("application/json")
                        .content("{\"email\":\"TEAM.MEMBER@EXAMPLE.TEST\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @Transactional
    void teamDirectoryShowsApprovedRosterAndKeepsPendingApplicantsLeaderOnly() throws Exception {
        Project project = persistProject(ProjectStatus.RECRUITING);
        User leader = directoryUser("team-directory-leader", "team-leader@example.test", "데모리더");
        User member = directoryUser("team-directory-member", "team-active@example.test", "데모멤버");
        User waiting = directoryUser("team-directory-waiting", "team-waiting@example.test", "대기멤버");
        User dropped = directoryUser("team-directory-dropped", "team-dropped@example.test", "탈퇴멤버");
        User pending = directoryUser("team-directory-pending", "team-pending@example.test", "미심사멤버");
        long projectId = project.getProjectId();
        memberProjects.create(projectId, member.getUserId(), MembershipRole.MEMBER, MembershipStatus.PARTICIPATION);
        memberProjects.create(projectId, leader.getUserId(), MembershipRole.LEADER, MembershipStatus.PARTICIPATION);
        memberProjects.create(projectId, waiting.getUserId(), MembershipRole.MEMBER, MembershipStatus.WAITING);
        memberProjects.create(projectId, dropped.getUserId(), MembershipRole.MEMBER, MembershipStatus.DROP);
        applications.submit(projectId, pending.getUserId(), Position.FRONTEND, "팀 참여 신청");
        String bearer = "Bearer " + tokens.issueAccessToken(pending.getUserId(), "USER");

        http.perform(get("/projects/{projectId}/team", projectId))
                .andExpect(status().isUnauthorized());
        http.perform(get("/projects/{projectId}/team", projectId).header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].nickname").value("데모리더"))
                .andExpect(jsonPath("$[0].membershipRole").value("LEADER"))
                .andExpect(jsonPath("$[0].membershipStatus").value("PARTICIPATION"))
                .andExpect(jsonPath("$[1].nickname").value("데모멤버"))
                .andExpect(jsonPath("$[1].membershipRole").value("MEMBER"))
                .andExpect(jsonPath("$[2].nickname").value("대기멤버"))
                .andExpect(jsonPath("$[2].membershipStatus").value("WAITING"))
                .andExpect(jsonPath("$[*].email").doesNotHaveJsonPath());
        http.perform(get("/projects/{projectId}/team", Long.MAX_VALUE).header("Authorization", bearer))
                .andExpect(status().isNotFound());

        String applicationsUrl = "/my-project/recruiting/{projectId}/applications";
        http.perform(get(applicationsUrl, projectId).header("Authorization", bearer))
                .andExpect(status().isForbidden());
        String leaderBearer = "Bearer " + tokens.issueAccessToken(leader.getUserId(), "USER");
        http.perform(get(applicationsUrl, projectId).header("Authorization", leaderBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].userId").value(pending.getUserId()))
                .andExpect(jsonPath("$.content[0].email").doesNotHaveJsonPath());
    }

    @Test
    @Transactional
    void myPageAllowsPartialEditsOnlyForTheAuthenticatedAccount() throws Exception {
        User profileUser = directoryUser("profile-edit-owner", "profile-owner@example.test", "프로필원본");
        User other = directoryUser("profile-edit-other", "profile-other@example.test", "사용중닉네임");
        stacks.insert(profileUser.getUserId(), StackType.LANGUAGE, "Java");
        String bearer = "Bearer " + tokens.issueAccessToken(profileUser.getUserId(), "USER");

        http.perform(get("/main/my-page")).andExpect(status().isUnauthorized());
        http.perform(patch("/main/my-page").header("Authorization", bearer).contentType("application/json")
                        .content("{\"nickname\":\" \"}"))
                .andExpect(status().isBadRequest());
        http.perform(patch("/main/my-page").header("Authorization", bearer).contentType("application/json")
                        .content("""
                                {"nickname":" 테스트프로필 ","intro":"수정 테스트","position":"BACKEND",
                                 "regions":"SEOUL","email":"should-not-change@example.test","userId":0}
                                """))
                .andExpect(status().isNoContent());
        http.perform(patch("/main/my-page").header("Authorization", bearer).contentType("application/json")
                        .content("{\"intro\":\"\"}"))
                .andExpect(status().isNoContent());
        http.perform(get("/main/my-page").header("Authorization", bearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nickname").value("테스트프로필"))
                .andExpect(jsonPath("$.intro").value(""))
                .andExpect(jsonPath("$.email").value("profile-owner@example.test"))
                .andExpect(jsonPath("$.position").value("BACKEND"))
                .andExpect(jsonPath("$.region").value("SEOUL"))
                .andExpect(jsonPath("$.stackResponseDtos[0].stackName").value("Java"));
        assertThat(users.findById(other.getUserId()).orElseThrow().getNickname()).isEqualTo("사용중닉네임");
        http.perform(patch("/main/my-page").header("Authorization", bearer).contentType("application/json")
                        .content("{\"nickname\":\"사용중닉네임\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("이미 사용 중인 닉네임입니다. 다른 닉네임을 입력해 주세요."));
    }

    @Test
    @Transactional
    void applicationSubmissionNotifiesTheLeaderAndOnlyTheRecipientCanReadIt() throws Exception {
        Project project = persistProject(ProjectStatus.RECRUITING);
        User leader = directoryUser("inbox-project-leader", "inbox-leader@example.test", "알림팀장");
        User applicant = directoryUser("inbox-project-applicant", "inbox-applicant@example.test", "알림지원자");
        long projectId = project.getProjectId();
        memberProjects.create(projectId, leader.getUserId(), MembershipRole.LEADER, MembershipStatus.PARTICIPATION);
        String applicantBearer = "Bearer " + tokens.issueAccessToken(applicant.getUserId(), "USER");
        String leaderBearer = "Bearer " + tokens.issueAccessToken(leader.getUserId(), "USER");
        String unread = "/main/notifications/unread";
        String history = "/main/notifications/inbox";
        String markRead = "/main/notifications/{notificationId}/read";

        http.perform(get(unread)).andExpect(status().isUnauthorized());
        http.perform(get(unread).header("Authorization", leaderBearer))
                .andExpect(jsonPath("$.unread").value(false));
        http.perform(post("/main/apply/{projectId}", projectId).header("Authorization", applicantBearer)
                        .param("position", "FRONTEND").param("content", "알림 검증용 지원서"))
                .andExpect(status().isOk());
        http.perform(post("/main/apply/{projectId}", projectId).header("Authorization", applicantBearer)
                        .param("position", "FRONTEND").param("content", "중복 지원서"))
                .andExpect(status().isConflict());
        http.perform(get(unread).header("Authorization", leaderBearer))
                .andExpect(jsonPath("$.unread").value(true));

        var leaderId = jdbc.queryForObject("SELECT notification_id FROM notification WHERE user_id = ?",
                Long.class, leader.getUserId());
        http.perform(get(history).header("Authorization", leaderBearer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCount").value(1))
                .andExpect(jsonPath("$.content[0].id").value(leaderId))
                .andExpect(jsonPath("$.content[0].type").value("APPLICATION_SUBMITTED"))
                .andExpect(jsonPath("$.content[0].content").value(
                        "새 지원서가 도착했습니다. " + project.getTitle() + " · 알림지원자 (FRONTEND). 내 모집 관리에서 확인하세요."))
                .andExpect(jsonPath("$.content[0].read").value(false));
        http.perform(get(unread).header("Authorization", leaderBearer))
                .andExpect(jsonPath("$.unread").value(true));
        http.perform(patch(markRead, leaderId).header("Authorization", applicantBearer))
                .andExpect(status().isNotFound());
        http.perform(patch(markRead, leaderId).header("Authorization", leaderBearer))
                .andExpect(status().isNoContent());
        http.perform(patch(markRead, leaderId).header("Authorization", leaderBearer))
                .andExpect(status().isNoContent());
        http.perform(get(unread).header("Authorization", leaderBearer))
                .andExpect(jsonPath("$.unread").value(false));
        http.perform(get(history).header("Authorization", leaderBearer))
                .andExpect(jsonPath("$.content[0].read").value(true));
    }

    private User directoryUser(String providerId, String email, String nickname) {
        User user = User.builder().provider(OAuth2Provider.GITHUB).providerId(providerId)
                .email(email).nickname(nickname).role("USER").build();
        persistUser(user);
        return user;
    }

    @Test
    void deploymentInfoReportsTheConfiguredRevisionWithoutAuthentication() throws Exception {
        http.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.build.revision").value("fixture-revision"));
    }

    @Test
    void swaggerDocumentsProtectedProjectEndpoints() throws Exception {
        http.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("DevAssist API"))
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
    void projectParticipantsCanManageAndSearchKnowledgeDocuments() throws Exception {
        Project project = persistProject();
        User owner = User.builder().provider(OAuth2Provider.GITHUB).providerId("knowledge-owner").role("USER").build();
        User outsider = User.builder().provider(OAuth2Provider.GITHUB).providerId("knowledge-outsider").role("USER").build();
        persistUser(owner);
        persistUser(outsider);
        memberProjects.create(project.getProjectId(), owner.getUserId(), MembershipRole.LEADER, MembershipStatus.PARTICIPATION);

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
            String endpoint = "/my-project/participation/{projectId}/knowledge/answer";
            String payload = """
                    {"query":"마일스톤 계획은?","previous":{"question":"프로젝트 일정이 있어요?","answer":"계획 문서가 있습니다."}}
                    """;
            http.perform(post(endpoint, projectId).header("Authorization",
                            "Bearer " + tokens.issueAccessToken(owner.getUserId(), "USER"))
                            .contentType("application/json").content(payload))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.mode").value("EXCERPTS"));
            http.perform(post(endpoint, projectId).header("Authorization",
                            "Bearer " + tokens.issueAccessToken(outsider.getUserId(), "USER"))
                            .contentType("application/json").content(payload))
                    .andExpect(status().isForbidden());
            authenticate(owner);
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
        Project completed = persistProject(ProjectStatus.COMPLETED);
        User member = User.builder().provider(OAuth2Provider.GITHUB).providerId("member-project-list")
                .role("USER").build();
        persistUser(member);
        memberProjects.create(active.getProjectId(), member.getUserId(), MembershipRole.LEADER, MembershipStatus.PARTICIPATION);
        memberProjects.create(completed.getProjectId(), member.getUserId(), MembershipRole.MEMBER, MembershipStatus.PARTICIPATION);

        assertThat(memberProjects.participating(member.getUserId())).singleElement().satisfies(project -> {
            assertThat(project.projectId()).isEqualTo(active.getProjectId());
            assertThat(project.membershipRole()).isEqualTo(MembershipRole.LEADER);
        });
        assertThat(memberProjects.completed(member.getUserId())).singleElement()
                .satisfies(project -> assertThat(project.projectId()).isEqualTo(completed.getProjectId()));
        assertThat(memberProjects.participating(member.getUserId() + 1)).isEmpty();
    }
}
