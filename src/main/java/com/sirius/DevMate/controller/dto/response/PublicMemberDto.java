package com.sirius.DevMate.controller.dto.response;

import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.user.Regions;
import com.sirius.DevMate.domain.common.user.SkillLevel;

public record PublicMemberDto(long userId, String nickname, String avatarUrl, String intro,
                              Position position, Regions region, SkillLevel skillLevel) {}
