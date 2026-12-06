package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.controller.dto.request.ReviewContentDto;
import com.sirius.DevMate.controller.dto.response.ReviewResponseDto;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface ProjectReviewMapper {
    @Select("SELECT star, content FROM review WHERE project_id = #{projectId} ORDER BY review_id")
    List<ReviewResponseDto> list(long projectId);

    @Insert("""
            INSERT INTO review (review_id, project_id, user_id, star, content)
            VALUES (nextval('review_seq'), #{projectId}, #{userId}, #{review.star}, #{review.content})
            ON CONFLICT DO NOTHING
            """)
    int create(@Param("projectId") long projectId, @Param("userId") long userId,
               @Param("review") ReviewContentDto review);
}
