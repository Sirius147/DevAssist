package com.sirius.DevMate.service.user;

import com.sirius.DevMate.controller.dto.response.PageList;
import com.sirius.DevMate.domain.common.sys.NotificationType;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import com.sirius.DevMate.exception.ProjectException;
import com.sirius.DevMate.repository.join.MembershipProjectMapper;
import com.sirius.DevMate.repository.user.NotificationInboxMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;


@Service
@Transactional
@RequiredArgsConstructor
public class NotificationService {

    private static final int INBOX_PAGE_SIZE = 20;

    private final NotificationInboxMapper notifications;
    private final MembershipProjectMapper memberships;
    private final UserService users;

    @Transactional(readOnly = true)
    public PageList<NotificationInboxMapper.InboxNotification> inbox(int page) {
        if (page < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "페이지 번호는 0 이상이어야 합니다.");
        }
        long userId = users.getUserId();
        var content = notifications.list(userId, INBOX_PAGE_SIZE, (long) page * INBOX_PAGE_SIZE);
        return new PageList<>(content, notifications.count(userId));
    }

    @Transactional(readOnly = true)
    public boolean hasUnread() {
        return notifications.hasUnread(users.getUserId());
    }

    public void read(long notificationId) {
        if (notifications.markRead(users.getUserId(), notificationId) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "알림을 찾을 수 없습니다.");
        }
    }

    private void createNotification(User user, NotificationType type, String content) {
        notifications.insert(user.getUserId(), type, content);
    }

    public void notifyApplicationSubmittedNotifications(User loginUser, Project project, Position position) throws ProjectException {

        String applicantContent = "프로젝트" + project.getTitle() + "에 지원 완료!";
        String applicant = loginUser.getNickname() == null ? "지원자" : loginUser.getNickname();
        String leaderContent = "새 지원서가 도착했습니다. " + project.getTitle() + " · " + applicant +
                " (" + position + "). 내 모집 관리에서 확인하세요.";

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
