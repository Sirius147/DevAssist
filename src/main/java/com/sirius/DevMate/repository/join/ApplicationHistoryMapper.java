package com.sirius.DevMate.repository.join;

import com.sirius.DevMate.controller.dto.response.ApplicationResponseDto;
import com.sirius.DevMate.controller.dto.response.RecruitingProjectApplicationsDto;
import com.sirius.DevMate.domain.common.project.ApplicationStatus;
import com.sirius.DevMate.domain.common.project.Position;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ApplicationHistoryMapper {
    @Select("""
            SELECT a.application_id, p.title, a.application_status, a.content
            FROM application a JOIN project p ON p.project_id = a.project_id
            WHERE a.user_id = #{userId}
            ORDER BY a.application_id DESC
            """)
    List<ApplicationResponseDto> listByUser(long userId);

    @Select("SELECT EXISTS (SELECT 1 FROM application WHERE project_id = #{projectId} AND user_id = #{userId})")
    boolean exists(@Param("projectId") long projectId, @Param("userId") long userId);

    record Candidate(long userId, Position position) {}

    @Insert("""
            INSERT INTO application (application_id, project_id, user_id, apply_position,
                                     content, application_status, created_at, updated_at)
            VALUES (nextval('application_seq'), #{projectId}, #{userId}, #{position}, #{content},
                    'STANDBY', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            ON CONFLICT DO NOTHING
            """)
    int submit(@Param("projectId") long projectId, @Param("userId") long userId,
               @Param("position") Position position, @Param("content") String content);

    @Select("""
            SELECT a.application_id, u.nickname, a.apply_position, a.content, a.application_status, a.user_id
            FROM application a JOIN users u ON u.user_id = a.user_id
            WHERE a.project_id = #{projectId} ORDER BY a.application_id
            """)
    List<RecruitingProjectApplicationsDto> listByProject(long projectId);

    @Select("""
            SELECT user_id, apply_position FROM application
            WHERE project_id = #{projectId} AND application_id = #{applicationId}
              AND application_status = 'STANDBY'
            FOR UPDATE
            """)
    Candidate lockPending(@Param("projectId") long projectId, @Param("applicationId") long applicationId);

    @Update("""
            UPDATE application SET application_status = #{status}, updated_at = CURRENT_TIMESTAMP
            WHERE project_id = #{projectId} AND application_id = #{applicationId}
              AND application_status = 'STANDBY'
            """)
    int decide(@Param("projectId") long projectId, @Param("applicationId") long applicationId,
               @Param("status") ApplicationStatus status);

    @Delete("""
            DELETE FROM application WHERE application_id = #{applicationId} AND user_id = #{userId}
              AND application_status = 'STANDBY'
            """)
    int cancel(@Param("applicationId") long applicationId, @Param("userId") long userId);}
