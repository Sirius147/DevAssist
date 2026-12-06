package com.sirius.DevMate.service.join;

import com.sirius.DevMate.controller.dto.response.ApplicationResponseDto;
import com.sirius.DevMate.controller.dto.response.PageList;
import com.sirius.DevMate.controller.dto.response.RecruitingProjectApplicationsDto;
import com.sirius.DevMate.domain.common.project.ApplicationStatus;
import com.sirius.DevMate.domain.common.project.MembershipRole;
import com.sirius.DevMate.domain.common.project.MembershipStatus;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.project.ProjectStatus;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import com.sirius.DevMate.repository.join.ApplicationHistoryMapper;
import com.sirius.DevMate.repository.join.MembershipProjectMapper;
import com.sirius.DevMate.repository.project.ProjectLifecycleMapper;
import com.sirius.DevMate.repository.project.ProjectRepository;
import com.sirius.DevMate.repository.user.UserRepository;
import com.sirius.DevMate.service.project.ProjectService;
import com.sirius.DevMate.service.user.NotificationService;
import com.sirius.DevMate.service.user.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicationService {
    private final UserService userService;
    private final ProjectService projectService;
    private final NotificationService notificationService;
    private final ProjectRepository projectRepository;
    private final MembershipProjectMapper memberships;
    private final ProjectLifecycleMapper lifecycle;
    private final ApplicationHistoryMapper applications;
    private final UserRepository userRepository;

    public ApplicationEligibility eligibility(long projectId) {
        Project project = requireProject(projectRepository.findById(projectId));
        long userId = userService.getUser().getUserId();
        String blocked = applicationBlock(projectId, userId);
        if (blocked != null) {
            return new ApplicationEligibility(List.of(), blocked);
        }
        List<Opening> openings = isRecruiting(project)
                ? Arrays.stream(Position.values())
                        .map(position -> new Opening(position, slotsLeft(project, position)))
                        .filter(opening -> opening.remaining() > 0)
                        .toList()
                : List.of();
        return new ApplicationEligibility(openings, openings.isEmpty() ? "현재 모집 중인 포지션이 없습니다." : null);
    }

    public record ApplicationEligibility(List<Opening> openings, String reason) {}
    public record Opening(Position position, int remaining) {}

    public void newApplication(Long projectId, Position position, String content) {
        Project project = requireProject(projectRepository.lockById(projectId));
        User applicant = userService.getUser();
        String blocked = applicationBlock(projectId, applicant.getUserId());
        if (blocked != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, blocked);
        }
        requireOpening(project, position);
        if (applications.submit(projectId, applicant.getUserId(), position, content) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 지원한 프로젝트입니다. 내 지원 이력을 확인해 주세요.");
        }
        notificationService.notifyApplicationSubmittedNotifications(applicant, project, position);
    }

    public PageList<RecruitingProjectApplicationsDto> getApplicationsByProjectId(Long projectId) {
        requireLeader(requireProject(projectRepository.findById(projectId)), userService.getUser());
        List<RecruitingProjectApplicationsDto> rows = applications.listByProject(projectId);
        return new PageList<>(rows, (long) rows.size());
    }

    public void processApplication(Long projectId, Long applicationId, Boolean accept) {
        Project project = requireProject(projectRepository.lockById(projectId));
        User leader = userService.getUser();
        requireLeader(project, leader);
        var candidate = applications.lockPending(projectId, applicationId);
        if (candidate == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "처리할 수 있는 지원서를 찾을 수 없습니다.");
        }
        User applicant = userRepository.findById(candidate.userId()).orElseThrow();
        if (!accept) {
            applications.decide(projectId, applicationId, ApplicationStatus.REJECT);
            notificationService.notifyApplicationRejectedNotification(applicant, project);
            return;
        }

        requireOpening(project, candidate.position());
        applications.decide(projectId, applicationId, ApplicationStatus.APPROVAL);
        memberships.create(projectId, applicant.getUserId(), MembershipRole.MEMBER, MembershipStatus.WAITING);
        lifecycle.addApprovedMember(projectId, candidate.position());
        notificationService.notifyApplicationAcceptedNotification(leader, applicant, project);
        if (project.getCurrentSize() + 1 == project.getRecruitSize()) {
            projectService.endRecruitingStartProject(projectId);
        }
    }

    public PageList<ApplicationResponseDto> getApplicationsByUserId() {
        List<ApplicationResponseDto> rows = applications.listByUser(userService.getUser().getUserId());
        return new PageList<>(rows, (long) rows.size());
    }

    public void deleteApplicationByApplicationId(Long applicationId) {
        if (applications.cancel(applicationId, userService.getUser().getUserId()) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "취소할 수 있는 지원서를 찾을 수 없습니다.");
        }
    }

    private Project requireProject(Project project) {
        if (project == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다.");
        }
        return project;
    }

    private void requireLeader(Project project, User user) {
        if (memberships.participantRole(project.getProjectId(), user.getUserId()) != MembershipRole.LEADER) {
            throw new AccessDeniedException("프로젝트 리더만 지원서를 관리할 수 있습니다.");
        }
    }

    private void requireOpening(Project project, Position position) {
        if (position == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지원 포지션이 필요합니다.");
        }
        if (!isRecruiting(project) || slotsLeft(project, position) <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "선택한 포지션은 모집이 마감됐습니다.");
        }
    }

    private boolean isRecruiting(Project project) {
        return project.getProjectStatus() == ProjectStatus.RECRUITING
                && project.getCurrentSize() < project.getRecruitSize();
    }

    private int slotsLeft(Project project, Position position) {
        return switch (position) {
            case BACKEND -> project.getBackendMembers() - project.getCurrentBackend();
            case FRONTEND -> project.getFrontendMembers() - project.getCurrentFrontend();
            case DESIGN -> project.getDesignMembers() - project.getCurrentDesign();
            case PM -> project.getPmMembers() - project.getCurrentPm();
        };
    }

    private String applicationBlock(long projectId, long userId) {
        if (memberships.exists(projectId, userId)) {
            return "이미 이 프로젝트의 리더 또는 멤버입니다.";
        }
        if (applications.exists(projectId, userId)) {
            return "이미 지원한 프로젝트입니다. 내 지원 이력을 확인해 주세요.";
        }
        return null;
    }
}
