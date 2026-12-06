package com.sirius.DevMate.repository.user;

import com.sirius.DevMate.controller.dto.response.ProjectTeamMemberDto;
import com.sirius.DevMate.controller.dto.response.PublicMemberDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Optional;

@Mapper
public interface MemberDirectoryMapper {
    String PROFILE_COLUMNS = """
            u.user_id, u.nickname, u.avatar_url, u.intro, u."position", u.region, u.skill_level
            """;

    @Select("SELECT " + PROFILE_COLUMNS + " FROM users u WHERE u.user_id = #{userId}")
    Optional<PublicMemberDto> publicProfile(long userId);

    @Select("SELECT " + PROFILE_COLUMNS + """
            FROM users u
            WHERE lower(btrim(u.email)) = lower(#{email})
            LIMIT 2
            """)
    List<PublicMemberDto> exactEmailMatches(String email);

    @Select("SELECT " + PROFILE_COLUMNS + """
            , m.membership_role, m.membership_status
            FROM membership m JOIN users u ON u.user_id = m.user_id
            WHERE m.project_id = #{projectId} AND m.membership_status IN ('PARTICIPATION', 'WAITING')
            ORDER BY CASE m.membership_role WHEN 'LEADER' THEN 0 ELSE 1 END, m.membership_id
            """)
    List<ProjectTeamMemberDto> projectTeam(long projectId);
}
