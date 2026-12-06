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
import com.sirius.DevMate.repository.join.MembershipRepository;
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

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class ApplicationService {
    private final UserService userService;
    private final ProjectService projectService;
    private final NotificationService notificationService;
    private final MembershipService membershipService;
    private final ProjectRepository projectRepository;
    private final MembershipRepository membershipRepository;
    private final ApplicationHistoryMapper applications;
    private final UserRepository userRepository;

    public void newApplication(Long projectId, Position position, String content) {
        Project project = requireProject(projectRepository.lockById(projectId));
        requireOpening(project, position);
        User applicant = userService.getUser();
        if (membershipRepository.existByUserId(applicant.getUserId(), projectId)
                || applications.submit(projectId, applicant.getUserId(), position, content) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "이미 지원했거나 참여 중인 프로젝트입니다.");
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
        membershipService.createMembership(applicant, project, MembershipRole.MEMBER, MembershipStatus.WAITING);
        project.addApprovedMember(candidate.position());
        notificationService.notifyApplicationAcceptedNotification(leader, applicant, project);
        if (project.getCurrentSize().equals(project.getRecruitSize())) {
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
        boolean leader = project.getMemberships().stream()
                .anyMatch(member -> member.getMembershipRole() == MembershipRole.LEADER
                        && member.getMembershipStatus() == MembershipStatus.PARTICIPATION
                        && user.getUserId().equals(member.getUser().getUserId()));
        if (!leader) {
            throw new AccessDeniedException("프로젝트 리더만 지원서를 관리할 수 있습니다.");
        }
    }

    private void requireOpening(Project project, Position position) {
        if (position == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "지원 포지션이 필요합니다.");
        }
        int remaining = switch (position) {
            case BACKEND -> project.getBackendMembers() - project.getCurrentBackend();
            case FRONTEND -> project.getFrontendMembers() - project.getCurrentFrontend();
            case DESIGN -> project.getDesignMembers() - project.getCurrentDesign();
            case PM -> project.getPmMembers() - project.getCurrentPm();
        };
        if (project.getProjectStatus() != ProjectStatus.RECRUITING
                || project.getCurrentSize() >= project.getRecruitSize() || remaining <= 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "해당 포지션은 모집 중이 아닙니다.");
        }
    }
}
