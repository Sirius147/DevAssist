package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.controller.dto.request.ProjectSearchRequestDto;
import com.sirius.DevMate.controller.dto.request.NewProjectDto;
import org.apache.ibatis.annotations.Insert;
import com.sirius.DevMate.controller.dto.response.AllProjectsResponseDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProjectSearchMapper {
    String FILTERS = """
            <where>
                <if test="filter.regions != null">AND preferred_region = #{filter.regions}</if>
                <if test="filter.collaborateStyle != null">AND collaborate_style = #{filter.collaborateStyle}</if>
                <if test="filter.skillLevel != null">AND project_level = #{filter.skillLevel}</if>
                <if test="filter.projectStatus != null">AND project_status = #{filter.projectStatus}</if>
            </where>
            """;

    String COLUMNS = """
            project_id, title, short_description, recruit_size, current_size, start_date, end_date,
                   collaborate_style, preferred_region, project_level, project_status, backend_members,
                   current_backend, frontend_members, current_frontend, design_members, current_design,
                   pm_members, current_pm
            """;

    @Select("""
            <script>
            SELECT\s""" + COLUMNS + """
            FROM project
            """ + FILTERS + """
            ORDER BY updated_at DESC, project_id DESC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AllProjectsResponseDto> search(@Param("filter") ProjectSearchRequestDto filter,
                                        @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script> SELECT count(*) FROM project " + FILTERS + "</script>")
    long count(@Param("filter") ProjectSearchRequestDto filter);

    @Select("""
            <script>
            SELECT\s""" + COLUMNS + """
            FROM project
            ORDER BY
            <choose>
                <when test="sort == 'updatedAt'">updated_at</when>
                <when test="sort == 'startDate'">start_date</when>
                <when test="sort == 'endDate'">end_date</when>
                <when test="sort == 'title'">title</when>
                <when test="sort == 'projectId'">project_id</when>
                <otherwise>created_at</otherwise>
            </choose>
            ASC NULLS LAST, project_id ASC
            LIMIT #{limit} OFFSET #{offset}
            </script>
            """)
    List<AllProjectsResponseDto> list(@Param("sort") String sort, @Param("limit") int limit,
                                     @Param("offset") long offset);

    @Select("SELECT count(*) FROM project")
    long countAll();

    @Select("SELECT nextval('project_seq')")
    long nextProjectId();

    @Insert("""
            INSERT INTO project (project_id, title, short_description, recruit_size, current_size,
                                 start_date, end_date, collaborate_style, preferred_region, project_level,
                                 project_status, backend_members, current_backend, frontend_members,
                                 current_frontend, design_members, current_design, pm_members, current_pm,
                                 created_at, updated_at)
            VALUES (#{id}, #{request.title}, #{request.shortDescription}, #{recruitSize}, #{currentSize},
                    #{request.startDate}, #{request.endDate}, #{request.collaborateStyle},
                    #{request.preferredRegion}, #{request.projectLevel}, 'RECRUITING',
                    #{request.backendMembers}, #{request.currentBackend},
                    #{request.frontendMembers}, #{request.currentFrontend},
                    #{request.designMembers}, #{request.currentDesign}, #{request.pmMembers},
                    #{request.currentPm}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    void create(@Param("id") long id, @Param("request") NewProjectDto request,
                @Param("recruitSize") int recruitSize, @Param("currentSize") int currentSize);
}
