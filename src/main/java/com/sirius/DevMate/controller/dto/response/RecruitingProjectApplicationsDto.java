package com.sirius.DevMate.controller.dto.response;

import com.sirius.DevMate.domain.common.project.ApplicationStatus;
import com.sirius.DevMate.domain.common.project.Position;

public record RecruitingProjectApplicationsDto(
        Long applicationId,
        String nickname,
        Position applyPosition,
        String content,
        ApplicationStatus applicationStatus,
        Long userId
) {
}
