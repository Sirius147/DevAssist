package com.sirius.DevMate.domain.user;

import com.sirius.DevMate.domain.common.BaseTimeEntity;
import com.sirius.DevMate.domain.common.sys.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification extends BaseTimeEntity {

    private Long notificationId;

    private User user;

    private NotificationType notificationType;

    private String content;

    private Instant readAt;

    private Boolean checked;

    public void checked() {
        this.checked = true;
    }
}
