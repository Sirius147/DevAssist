package com.sirius.DevMate.service.project;

import com.sirius.DevMate.domain.common.project.MembershipStatus;
import com.sirius.DevMate.domain.common.project.MembershipRole;
import com.sirius.DevMate.domain.common.project.ProjectStatus;
import com.sirius.DevMate.domain.join.Membership;
import com.sirius.DevMate.controller.dto.request.ReviewContentDto;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import com.sirius.DevMate.repository.project.ProjectLifecycleMapper;
import com.sirius.DevMate.repository.project.ProjectRepository;
import com.sirius.DevMate.service.user.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import com.sirius.DevMate.repository.project.ProjectDocumentMapper;
import com.sirius.DevMate.repository.project.ProjectTodoMapper;
import com.sirius.DevMate.repository.project.ProjectReviewMapper;
import com.sirius.DevMate.repository.project.ProjectSearchMapper;
import com.sirius.DevMate.controller.dto.request.UpdateDocRequestDto;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class ProjectCollaborationTest {
    private final UserService users = mock(UserService.class);
    private final ProjectRepository projects = mock(ProjectRepository.class);
    private final ProjectReviewMapper reviews = mock(ProjectReviewMapper.class);
    private final ProjectLifecycleMapper lifecycle = mock(ProjectLifecycleMapper.class);
    private final ProjectService service = new ProjectService(users, null, null, projects, null, mock(ProjectDocumentMapper.class), mock(ProjectTodoMapper.class), reviews, mock(ProjectSearchMapper.class), lifecycle, null);

    @Test
    void nonParticipantCannotReadProjectDocuments() {
        when(projects.findById(1L)).thenReturn(Project.builder().build());
        when(users.getUser()).thenReturn(User.builder().userId(9L).build());

        assertThatThrownBy(() -> service.getDoc(1L)).isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void participantCannotModifyOrDeleteResourcesOutsideTheProject() {
        User user = User.builder().userId(9L).build();
        Project project = Project.builder().build();
        project.getMemberships().add(Membership.builder().user(user)
                .membershipStatus(MembershipStatus.PARTICIPATION).build());
        when(projects.findById(1L)).thenReturn(project);
        when(users.getUser()).thenReturn(user);

        assertThatThrownBy(() -> service.updateDoc(1L, 77L, new UpdateDocRequestDto("changed", null, null, null, null)))
                .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.deleteTodoList(1L, 77L))
                .isInstanceOf(ResponseStatusException.class);
        org.mockito.Mockito.verify(projects, org.mockito.Mockito.times(2)).findById(1L);
        verifyNoMoreInteractions(projects);
    }

    @Test
    void onlyLeaderCanCompleteAnInProgressProject() {
        User leader = User.builder().userId(9L).build();
        User member = User.builder().userId(10L).build();
        Project project = Project.builder().projectStatus(ProjectStatus.IN_PROGRESS).build();
        project.getMemberships().add(Membership.builder().user(leader)
                .membershipRole(MembershipRole.LEADER).membershipStatus(MembershipStatus.PARTICIPATION).build());
        project.getMemberships().add(Membership.builder().user(member)
                .membershipRole(MembershipRole.MEMBER).membershipStatus(MembershipStatus.PARTICIPATION).build());
        when(projects.lockById(1L)).thenReturn(project);
        when(users.getUser()).thenReturn(member);

        assertThatThrownBy(() -> service.completeProject(1L)).isInstanceOf(AccessDeniedException.class);
        when(users.getUser()).thenReturn(leader);
        when(lifecycle.transition(1L, ProjectStatus.IN_PROGRESS, ProjectStatus.COMPLETED)).thenReturn(1, 0);
        service.completeProject(1L);
        assertThatThrownBy(() -> service.completeProject(1L)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void memberCanReviewOnlyOnceAndOnlyAfterCompletion() {
        User member = User.builder().userId(10L).build();
        Project project = Project.builder().projectStatus(ProjectStatus.IN_PROGRESS).build();
        project.getMemberships().add(Membership.builder().user(member)
                .membershipRole(MembershipRole.MEMBER).membershipStatus(MembershipStatus.PARTICIPATION).build());
        when(projects.findById(1L)).thenReturn(project);
        when(users.getUser()).thenReturn(member);
        ReviewContentDto review = new ReviewContentDto(5, "Collaboration went well.");

        assertThatThrownBy(() -> service.peerReview(1L, review)).isInstanceOf(ResponseStatusException.class);
        project.completeProject();
        when(reviews.create(1L, 10L, review)).thenReturn(1, 0);
        service.peerReview(1L, review);

        assertThatThrownBy(() -> service.peerReview(1L, review)).isInstanceOf(ResponseStatusException.class);
    }
}
