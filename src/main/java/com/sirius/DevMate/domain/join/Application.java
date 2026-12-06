package com.sirius.DevMate.domain.join;

import com.sirius.DevMate.domain.common.BaseTimeEntity;
import com.sirius.DevMate.domain.common.project.ApplicationStatus;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Application extends BaseTimeEntity {

    private Long applicationId;

    private User user;

    private Project project;

    private Position applyPosition;

    private String content;

    private ApplicationStatus applicationStatus;

    public void changeApplicationStatus(ApplicationStatus applicationStatus) {
        this.applicationStatus = applicationStatus;
    }
}
