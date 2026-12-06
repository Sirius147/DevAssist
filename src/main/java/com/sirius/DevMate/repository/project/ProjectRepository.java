package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.domain.project.Project;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProjectRepository {
    String BY_ID = """
            SELECT project_id AS "projectId", title, short_description AS "shortDescription",
                   recruit_size AS "recruitSize", current_size AS "currentSize",
                   start_date AS "startDate", end_date AS "endDate", collaborate_style AS "collaborateStyle",
                   preferred_region AS "preferredRegion", project_level AS "projectLevel",
                   project_status AS "projectStatus", backend_members AS "backendMembers",
                   current_backend AS "currentBackend", frontend_members AS "frontendMembers",
                   current_frontend AS "currentFrontend", design_members AS "designMembers",
                   current_design AS "currentDesign", pm_members AS "pmMembers", current_pm AS "currentPm",
                   created_at AS "createdAt", updated_at AS "updatedAt"
            FROM project WHERE project_id = #{id}
            """;

    @Select(BY_ID)
    Project findById(Long id);

    @Select(BY_ID + " FOR UPDATE")
    @Options(useCache = false, flushCache = Options.FlushCachePolicy.TRUE)
    Project lockById(Long id);
}
