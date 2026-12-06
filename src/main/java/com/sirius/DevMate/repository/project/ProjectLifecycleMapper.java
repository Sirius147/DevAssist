package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.project.ProjectStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProjectLifecycleMapper {
    @Update("""
            UPDATE project
            SET current_size = current_size + 1,
                current_backend = current_backend + CASE WHEN #{position} = 'BACKEND' THEN 1 ELSE 0 END,
                current_frontend = current_frontend + CASE WHEN #{position} = 'FRONTEND' THEN 1 ELSE 0 END,
                current_design = current_design + CASE WHEN #{position} = 'DESIGN' THEN 1 ELSE 0 END,
                current_pm = current_pm + CASE WHEN #{position} = 'PM' THEN 1 ELSE 0 END,
                updated_at = CURRENT_TIMESTAMP
            WHERE project_id = #{projectId}
            """)
    void addApprovedMember(@Param("projectId") long projectId, @Param("position") Position position);

    @Update("""
            UPDATE project SET project_status = #{next}, updated_at = CURRENT_TIMESTAMP
            WHERE project_id = #{projectId} AND project_status = #{expected}
            """)
    int transition(@Param("projectId") long projectId, @Param("expected") ProjectStatus expected,
                   @Param("next") ProjectStatus next);
}
