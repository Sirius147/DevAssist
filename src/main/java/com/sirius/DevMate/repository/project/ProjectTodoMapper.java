package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.controller.dto.request.NewToDoListRequestDto;
import com.sirius.DevMate.controller.dto.request.UpdateTodoListRequestDto;
import com.sirius.DevMate.controller.dto.response.TodoListDto;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface ProjectTodoMapper {
    @Select("""
            SELECT t.to_do_list_id, p.title AS project_title, t.title, t.position, t.content, t.priority,
                   t.start_date, t.end_date, t.done, t.updated_at
            FROM to_do_list t JOIN project p ON p.project_id = t.project_id
            WHERE t.project_id = #{projectId}
            ORDER BY CASE t.priority WHEN 'HIGH' THEN 0 WHEN 'MEDIUM' THEN 1 ELSE 2 END,
                     t.end_date NULLS LAST, t.to_do_list_id
            """)
    List<TodoListDto> list(long projectId);

    @Insert("""
            INSERT INTO to_do_list (to_do_list_id, project_id, title, position, content,
                                    priority, start_date, end_date, done, created_at, updated_at)
            VALUES (nextval('to_do_list_seq'), #{projectId}, #{todo.title}, #{todo.position},
                    #{todo.content}, #{todo.priority}, #{todo.startDate}, #{todo.endDate},
                    COALESCE(#{todo.done,jdbcType=BOOLEAN}, false), CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """)
    void create(@Param("projectId") long projectId, @Param("todo") NewToDoListRequestDto todo);

    @Update("""
            <script>
            UPDATE to_do_list
            <set>
                <if test="todo.title != null">title = #{todo.title},</if>
                <if test="todo.position != null">position = #{todo.position},</if>
                <if test="todo.content != null">content = #{todo.content},</if>
                <if test="todo.priority != null">priority = #{todo.priority},</if>
                <if test="todo.startDate != null">start_date = #{todo.startDate},</if>
                <if test="todo.endDate != null">end_date = #{todo.endDate},</if>
                <if test="todo.done != null">done = #{todo.done},</if>
                updated_at = CURRENT_TIMESTAMP
            </set>
            WHERE project_id = #{projectId} AND to_do_list_id = #{todoId}
            </script>
            """)
    int update(@Param("projectId") long projectId, @Param("todoId") long todoId,
               @Param("todo") UpdateTodoListRequestDto todo);

    @Delete("DELETE FROM to_do_list WHERE project_id = #{projectId} AND to_do_list_id = #{todoId}")
    int delete(@Param("projectId") long projectId, @Param("todoId") long todoId);
}
