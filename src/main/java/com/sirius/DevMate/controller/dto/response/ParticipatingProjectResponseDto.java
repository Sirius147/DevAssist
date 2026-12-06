package com.sirius.DevMate.controller.dto.response;

import com.sirius.DevMate.domain.common.project.ProjectStatus;
import com.sirius.DevMate.domain.common.project.MembershipRole;

public record ParticipatingProjectResponseDto(
        Long projectId,
        String title,
        String shortDescription,
        ProjectStatus projectStatus,
        MembershipRole membershipRole
) {
}
