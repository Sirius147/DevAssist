package com.sirius.DevMate.repository.join;

import com.sirius.DevMate.controller.dto.response.CompletedProjectResponseDto;
import com.sirius.DevMate.controller.dto.response.ParticipatingProjectResponseDto;
import com.sirius.DevMate.controller.dto.response.RecruitingProjectResponseDto;
import com.sirius.DevMate.domain.common.project.MembershipRole;
import com.sirius.DevMate.domain.common.project.MembershipStatus;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MembershipProjectMapper {
    @Insert("""
            INSERT INTO membership (membership_id, project_id, user_id, membership_role,
                                    membership_status, created_at, updated_at)
            VALUES (nextval('membership_seq'), #{projectId}, #{userId}, #{role}, #{status},
                    CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    void create(@Param("projectId") long projectId, @Param("userId") long userId,
                @Param("role") MembershipRole role, @Param("status") MembershipStatus status);

    @Select("""
            SELECT EXISTS (SELECT 1 FROM membership WHERE project_id = #{projectId} AND user_id = #{userId})
            """)
    boolean exists(@Param("projectId") long projectId, @Param("userId") long userId);

    @Select("""
            SELECT membership_role FROM membership
            WHERE project_id = #{projectId} AND user_id = #{userId} AND membership_status = 'PARTICIPATION'
            """)
    MembershipRole participantRole(@Param("projectId") long projectId, @Param("userId") long userId);

    @Select("""
            SELECT user_id FROM membership
            WHERE project_id = #{projectId} AND membership_role = 'LEADER'
            ORDER BY membership_id LIMIT 1
            """)
    Long leaderId(long projectId);

    @Select("""
            SELECT p.project_id, p.title, p.recruit_size, p.current_size, p.backend_members,
                   p.current_backend, p.frontend_members, p.current_frontend, p.design_members,
                   p.current_design, p.pm_members, p.current_pm, p.project_status
            FROM membership m JOIN project p ON p.project_id = m.project_id
            WHERE m.user_id = #{userId} AND m.membership_role = 'LEADER'
            ORDER BY m.membership_id
            """)
    List<RecruitingProjectResponseDto> ledProjects(long userId);

    @Update("""
            UPDATE membership SET membership_status = 'PARTICIPATION', updated_at = CURRENT_TIMESTAMP
            WHERE project_id = #{projectId} AND membership_status = 'WAITING'
            """)
    void activateWaiting(long projectId);

    @Select("""
            SELECT p.project_id, p.title, p.short_description, p.project_status, m.membership_role
            FROM membership m JOIN project p ON p.project_id = m.project_id
            WHERE m.user_id = #{userId} AND m.membership_status = 'PARTICIPATION'
              AND p.project_status = 'IN_PROGRESS'
            ORDER BY m.membership_id
            """)
    List<ParticipatingProjectResponseDto> participating(long userId);

    @Select("""
            SELECT p.project_id, p.title, p.short_description, p.project_status
            FROM membership m JOIN project p ON p.project_id = m.project_id
            WHERE m.user_id = #{userId} AND m.membership_status = 'PARTICIPATION'
              AND p.project_status = 'COMPLETED'
            ORDER BY m.membership_id
            """)
    List<CompletedProjectResponseDto> completed(long userId);
}
