package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.controller.dto.request.KnowledgeDocumentRequest;
import com.sirius.DevMate.controller.dto.response.KnowledgeDocumentDto;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface KnowledgeDocumentMapper {
    @Select("""
            SELECT document_id, category, title, content, updated_at
            FROM knowledge_document WHERE project_id = #{projectId} ORDER BY document_id
            """)
    List<KnowledgeDocumentDto> list(long projectId);

    @Insert("""
            INSERT INTO knowledge_document (project_id, category, title, content)
            VALUES (#{projectId}, #{document.category}, #{document.title}, #{document.content})
            """)
    void insert(@Param("projectId") long projectId, @Param("document") KnowledgeDocumentRequest document);

    @Update("""
            UPDATE knowledge_document
            SET category = #{document.category}, title = #{document.title}, content = #{document.content},
                updated_at = CURRENT_TIMESTAMP
            WHERE project_id = #{projectId} AND document_id = #{documentId}
            """)
    int update(@Param("projectId") long projectId, @Param("documentId") long documentId,
               @Param("document") KnowledgeDocumentRequest document);

    @Delete("DELETE FROM knowledge_document WHERE project_id = #{projectId} AND document_id = #{documentId}")
    int delete(@Param("projectId") long projectId, @Param("documentId") long documentId);
}
