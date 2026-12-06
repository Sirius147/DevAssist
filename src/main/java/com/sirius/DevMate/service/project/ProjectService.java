package com.sirius.DevMate.service.project;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

import com.sirius.DevMate.controller.dto.request.*;
import com.sirius.DevMate.controller.dto.response.*;
import com.sirius.DevMate.domain.common.project.*;
import com.sirius.DevMate.domain.join.Membership;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import com.sirius.DevMate.exception.ProjectException;
import com.sirius.DevMate.exception.UserNotFound;
import com.sirius.DevMate.repository.join.MembershipRepository;
import com.sirius.DevMate.repository.join.MembershipProjectMapper;
import com.sirius.DevMate.repository.project.ProjectLifecycleMapper;
import com.sirius.DevMate.repository.project.ProjectRepository;
import com.sirius.DevMate.repository.project.ProjectDocumentMapper;
import com.sirius.DevMate.repository.project.ProjectTodoMapper;
import com.sirius.DevMate.repository.project.ProjectReviewMapper;
import com.sirius.DevMate.repository.project.ProjectSearchMapper;
import com.sirius.DevMate.service.join.MembershipService;
import com.sirius.DevMate.service.user.NotificationService;
import com.sirius.DevMate.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Service
@Transactional
@RequiredArgsConstructor
public class ProjectService {

    private final UserService userService;
    private final MembershipService membershipService;
    private final NotificationService notificationService;
    private final ProjectRepository projectRepository;
    private final MembershipRepository membershipRepository;
    private final ProjectDocumentMapper documentMapper;
    private final ProjectTodoMapper todoMapper;
    private final ProjectReviewMapper reviewMapper;
    private final ProjectSearchMapper searchMapper;
    private final ProjectLifecycleMapper lifecycle;
    private final MembershipProjectMapper projectMemberships;
    private static final Integer LIST_SIZE = 10;

    public void newProject(NewProjectDto newProjectDto) throws UserNotFound, ProjectException {

        Integer recruitSize = newProjectDto.backendMembers() + newProjectDto.frontendMembers() +
                newProjectDto.pmMembers() + newProjectDto.designMembers();

        Integer currentSize = newProjectDto.currentBackend() + newProjectDto.currentFrontend() +
                newProjectDto.currentDesign() + newProjectDto.currentPm();


        if (newProjectDto.backendMembers() - newProjectDto.currentBackend() < 0) {
            throw new ProjectException("현재 백엔드 인원이 전체 백엔드 인원보다 많습니다!");
        }
        if (newProjectDto.frontendMembers() - newProjectDto.currentFrontend() < 0) {
            throw new ProjectException("현재 프론트 인원이 전체 프론트 인원보다 많습니다!");
        }
        if (newProjectDto.designMembers() - newProjectDto.currentDesign() < 0) {
            throw new ProjectException("현재 디자인 인원이 전체 디자인 인원보다 많습니다!");
        }
        if (newProjectDto.pmMembers() - newProjectDto.currentPm() < 0) {
            throw new ProjectException("현재 pm 인원이 전체 pm 인원보다 많습니다!");
        }

        User leader = userService.getUser();
        long projectId = searchMapper.nextProjectId();
        searchMapper.create(projectId, newProjectDto, recruitSize, currentSize);
        Project project = projectRepository.findById(projectId);
        membershipService.createMembership(leader, project, MembershipRole.LEADER, MembershipStatus.PARTICIPATION);
    }


    public Project getProjectById(Long id) {
         return projectRepository.findById(id);
    }

    public List<Membership> getMemberships(Project project) {
        return membershipRepository.findByProjectId(project.getProjectId());
    }

    public PageList<AllProjectsResponseDto> showAllProjects(PageRequestDto request) {
        return new PageList<>(searchMapper.list(request.sortBy(), LIST_SIZE, pageOffset(request.page())),
                searchMapper.countAll());
    }


    public PageList<AllProjectsResponseDto> searchProject(ProjectSearchRequestDto filter) {
        return new PageList<>(searchMapper.search(filter, LIST_SIZE, pageOffset(filter.getPage())), searchMapper.count(filter));
    }


    public PageList<RecruitingProjectResponseDto> showRecruitingProjects() throws UserNotFound {
        User loginUser = userService.getUser();
        List<Membership> leaderMemberships = membershipService.getLeaderMembership(loginUser);
        if (leaderMemberships.isEmpty()) {
            return new PageList<>(null, 0L);
        } else {

            List<RecruitingProjectResponseDto> recruitingProjectResponseDtos = new ArrayList<>();
            for (Membership membership : leaderMemberships) {
                recruitingProjectResponseDtos.add(
                        new RecruitingProjectResponseDto(
                                membership.getProject().getProjectId(),
                                membership.getProject().getTitle(),
                                membership.getProject().getRecruitSize(),
                                membership.getProject().getCurrentSize(),
                                membership.getProject().getBackendMembers(),
                                membership.getProject().getCurrentBackend(),
                                membership.getProject().getFrontendMembers(),
                                membership.getProject().getCurrentFrontend(),
                                membership.getProject().getDesignMembers(),
                                membership.getProject().getCurrentDesign(),
                                membership.getProject().getPmMembers(),
                                membership.getProject().getCurrentPm(),
                                membership.getProject().getProjectStatus()
                        ));

            }

            return new PageList<>(recruitingProjectResponseDtos, (long) leaderMemberships.size());
        }
    }

    public PageList<TodoListDto> getTodoList(Long projectId) {
        requireParticipant(projectId);
        List<TodoListDto> todos = todoMapper.list(projectId);
        return new PageList<>(todos, (long) todos.size());
    }


    public PageList<DocDto> getDoc(Long projectId) {
        requireParticipant(projectId);
        List<DocDto> documents = documentMapper.list(projectId);
        return new PageList<>(documents, (long) documents.size());
    }

    public void createNewDoc(Long projectId, NewDocRequestDto request) {
        requireParticipant(projectId);
        documentMapper.create(projectId, request);
    }

    public void updateDoc(Long projectId, Long docId, UpdateDocRequestDto request) {
        requireParticipant(projectId);
        if (documentMapper.update(projectId, docId, request) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다.");
        }
    }

    public void deleteDoc(Long projectId, Long docId) {
        requireParticipant(projectId);
        if (documentMapper.delete(projectId, docId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "문서를 찾을 수 없습니다.");
        }
    }


    public void createNewToDoList(Long projectId, NewToDoListRequestDto todo) {
        requireParticipant(projectId);
        todoMapper.create(projectId, todo);
    }

    public void updateTodoList(Long projectId, Long todoId, UpdateTodoListRequestDto todo) {
        requireParticipant(projectId);
        if (todoMapper.update(projectId, todoId, todo) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "할 일을 찾을 수 없습니다.");
        }
    }

    public void deleteTodoList(Long projectId, Long todoId) {
        requireParticipant(projectId);
        if (todoMapper.delete(projectId, todoId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "할 일을 찾을 수 없습니다.");
        }
    }


    public void completeProject(Long projectId) {
        requireLockedLeader(projectId);
        transition(projectId, ProjectStatus.IN_PROGRESS, ProjectStatus.COMPLETED);
    }

    public void startProjectAsLeader(Long projectId) {
        startProject(requireLockedLeader(projectId));
    }

    public void endRecruitingStartProject(Long projectId) {
        Project project = projectRepository.lockById(projectId);
        if (project == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다.");
        }
        startProject(project);
    }

    private void startProject(Project project) {
        long projectId = project.getProjectId();
        transition(projectId, ProjectStatus.RECRUITING, ProjectStatus.IN_PROGRESS);
        projectMemberships.activateWaiting(projectId);
        notificationService.notifyProjectStart(projectId, project.getTitle());
    }

    private void transition(long projectId, ProjectStatus expected, ProjectStatus next) {
        if (lifecycle.transition(projectId, expected, next) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "현재 상태에서 프로젝트 상태를 변경할 수 없습니다.");
        }
    }

    public PageList<ReviewResponseDto> getPeerReview(Long projectId) {
        requireStatus(requireParticipant(projectId), ProjectStatus.COMPLETED);
        List<ReviewResponseDto> reviews = reviewMapper.list(projectId);
        return new PageList<>(reviews, (long) reviews.size());
    }

    public void peerReview(Long projectId, ReviewContentDto review) throws UserNotFound {
        requireStatus(requireParticipant(projectId), ProjectStatus.COMPLETED);
        if (reviewMapper.create(projectId, userService.getUser().getUserId(), review) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 프로젝트 리뷰를 작성했습니다.");
        }
    }


    public Project requireParticipant(Long projectId) {
        Project project = projectRepository.findById(projectId);
        if (project == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다.");
        }
        Long userId = userService.getUser().getUserId();
        boolean participant = project.getMemberships().stream()
                .anyMatch(membership -> userId.equals(membership.getUser().getUserId())
                        && membership.getMembershipStatus() == MembershipStatus.PARTICIPATION);
        if (!participant) {
            throw new AccessDeniedException("프로젝트 참여자만 접근할 수 있습니다.");
        }
        return project;
    }

    private Project requireLockedLeader(Long projectId) {
        Project project = projectRepository.lockById(projectId);
        if (project == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다.");
        }
        Long userId = userService.getUser().getUserId();
        boolean leader = project.getMemberships().stream()
                .anyMatch(membership -> userId.equals(membership.getUser().getUserId())
                        && membership.getMembershipRole() == MembershipRole.LEADER
                        && membership.getMembershipStatus() == MembershipStatus.PARTICIPATION);
        if (!leader) {
            throw new AccessDeniedException("프로젝트 리더만 상태를 변경할 수 있습니다.");
        }
        return project;
    }

    private void requireStatus(Project project, ProjectStatus expected) {
        if (project == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다.");
        }
        if (project.getProjectStatus() != expected) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "현재 상태에서 프로젝트 상태를 변경할 수 없습니다.");
        }
    }

    private long pageOffset(Integer requestedPage) {
        int page = requestedPage == null ? 0 : requestedPage;
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호는 0 이상이어야 합니다.");
        }
        return (long) page * LIST_SIZE;
    }
}
