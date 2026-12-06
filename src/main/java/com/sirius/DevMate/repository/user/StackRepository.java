package com.sirius.DevMate.repository.user;

import com.sirius.DevMate.controller.dto.response.StackResponseDto;
import com.sirius.DevMate.domain.common.user.StackType;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface StackRepository {
    @Select("SELECT user_id FROM users WHERE user_id = #{userId} FOR UPDATE")
    long lockOwner(long userId);

    @Select("SELECT stack_type, stack_name FROM stack WHERE user_id = #{userId} ORDER BY stack_id")
    List<StackResponseDto> findByUser(long userId);

    @Insert("""
            INSERT INTO stack (stack_id, user_id, stack_type, stack_name)
            SELECT nextval('stack_seq'), #{userId}, #{type}, #{name}
            WHERE NOT EXISTS (
                SELECT 1 FROM stack WHERE user_id = #{userId}
                  AND stack_type IS NOT DISTINCT FROM #{type} AND stack_name = #{name}
            )
            """)
    void insert(@Param("userId") long userId, @Param("type") StackType type, @Param("name") String name);

    @Update("""
            UPDATE stack SET stack_name = #{name}
            WHERE stack_id = (
                SELECT stack_id FROM stack WHERE user_id = #{userId} AND stack_type = #{type}
                ORDER BY stack_id LIMIT 1
            )
            AND NOT EXISTS (
                SELECT 1 FROM stack
                WHERE user_id = #{userId} AND stack_type = #{type} AND stack_name = #{name}
            )
            """)
    int updateFirst(@Param("userId") long userId, @Param("type") StackType type, @Param("name") String name);
}
