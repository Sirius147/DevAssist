package com.sirius.DevMate.service.user;

import com.sirius.DevMate.domain.common.sys.NotificationType;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import com.sirius.DevMate.exception.ProjectException;
import com.sirius.DevMate.repository.join.MembershipProjectMapper;
import com.sirius.DevMate.repository.user.NotificationInboxMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationInboxMapper notifications;
    private final MembershipProjectMapper memberships;

    private void createNotification(User user, NotificationType type, String content) {
        notifications.insert(user.getUserId(), type, content);
    }

    public void notifyApplicationSubmittedNotifications(User loginUser, Project project, Position position) throws ProjectException {

        String applicantContent = "프로젝트" + project.getTitle() + "에 지원 완료!";
        String leaderContent = "프로젝트" + project.getTitle() + "에 지원자: " +
                loginUser.getNickname() + "가 포지션: " + position +
                "으로 지원하였습니다!";

        Long leaderId = memberships.leaderId(project.getProjectId());
        if (leaderId == null) {
            throw new ProjectException("leader Not Found");
        }

        createNotification(loginUser, NotificationType.APPLICATION_SUBMITTED, applicantContent);
        notifications.insert(leaderId, NotificationType.APPLICATION_SUBMITTED, leaderContent);

    }

    public void notifyApplicationAcceptedNotification(User leaderUser, User applicantUser, Project project) throws ProjectException {

        createNotification(leaderUser, NotificationType.APPLICATION_ACCEPTED,
                "프로젝트" + project.getTitle() + " 에 지원자 " + applicantUser.getNickname() +
                        " 승인 완료");

        createNotification(applicantUser, NotificationType.APPLICATION_ACCEPTED,
                "프로젝트" + project.getTitle() + " 에 참가 승인 되었습니다");
    }

    public void notifyProjectStart(long projectId, String title) {
        notifications.notifyProjectStart(projectId,
                "프로젝트" + title + "(이)가 시작하였습니다! 내 프로젝트 창에서 확인하세요");
    }

    public void notifyApplicationRejectedNotification(User applicant, Project project) {
        createNotification(applicant, NotificationType.APPLICATION_REJECTED,
                "지원하신 프로젝트 " + project.getTitle() + " 에 참여 거부 되었습니다");
    }
}
