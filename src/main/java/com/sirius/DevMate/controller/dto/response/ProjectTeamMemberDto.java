package com.sirius.DevMate.controller.dto.response;

import com.sirius.DevMate.domain.common.project.MembershipRole;
import com.sirius.DevMate.domain.common.project.MembershipStatus;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.user.Regions;
import com.sirius.DevMate.domain.common.user.SkillLevel;

public record ProjectTeamMemberDto(long userId, String nickname, String avatarUrl, String intro,
                                   Position position, Regions region, SkillLevel skillLevel,
                                   MembershipRole membershipRole, MembershipStatus membershipStatus) {}
