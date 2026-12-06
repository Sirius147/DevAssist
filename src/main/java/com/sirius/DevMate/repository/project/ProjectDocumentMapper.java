package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.controller.dto.request.NewDocRequestDto;
import com.sirius.DevMate.controller.dto.request.UpdateDocRequestDto;
import com.sirius.DevMate.controller.dto.response.DocDto;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ProjectDocumentMapper {
    @Select("""
            SELECT d.doc_id, p.title, d.name, d.method, d.path, d.response_example, d.parameter
            FROM doc d JOIN project p ON p.project_id = d.project_id
            WHERE d.project_id = #{projectId}
            ORDER BY d.doc_id
            """)
    List<DocDto> list(long projectId);

    @Insert("""
            INSERT INTO doc (doc_id, project_id, name, method, path, response_example, parameter,
                             created_at, updated_at)
            VALUES (nextval('doc_seq'), #{projectId}, #{doc.name}, #{doc.method}, #{doc.path},
                    #{doc.responseExample}, #{doc.parameter}, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    void create(@Param("projectId") long projectId, @Param("doc") NewDocRequestDto doc);

    @Update("""
            <script>
            UPDATE doc
            <set>
                <if test="doc.name != null">name = #{doc.name},</if>
                <if test="doc.method != null">method = #{doc.method},</if>
                <if test="doc.path != null">path = #{doc.path},</if>
                <if test="doc.responseExample != null">response_example = #{doc.responseExample},</if>
                <if test="doc.parameter != null">parameter = #{doc.parameter},</if>
                updated_at = CURRENT_TIMESTAMP
            </set>
            WHERE project_id = #{projectId} AND doc_id = #{docId}
            </script>
            """)
    int update(@Param("projectId") long projectId, @Param("docId") long docId,
               @Param("doc") UpdateDocRequestDto doc);

    @Delete("DELETE FROM doc WHERE project_id = #{projectId} AND doc_id = #{docId}")
    int delete(@Param("projectId") long projectId, @Param("docId") long docId);
}
