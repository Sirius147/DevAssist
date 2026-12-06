package com.sirius.DevMate.repository.join;

import com.sirius.DevMate.controller.dto.response.CompletedProjectResponseDto;
import com.sirius.DevMate.controller.dto.response.ParticipatingProjectResponseDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface MembershipProjectMapper {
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
