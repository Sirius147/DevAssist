package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.domain.common.project.ProjectStatus;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface ProjectLifecycleMapper {
    @Update("""
            UPDATE project SET project_status = #{next}, updated_at = CURRENT_TIMESTAMP
            WHERE project_id = #{projectId} AND project_status = #{expected}
            """)
    int transition(@Param("projectId") long projectId, @Param("expected") ProjectStatus expected,
                   @Param("next") ProjectStatus next);
}
