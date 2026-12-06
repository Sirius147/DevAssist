package com.sirius.DevMate.domain.join;

import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.domain.user.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter @NoArgsConstructor @AllArgsConstructor @Builder
public class Review {

    private Long reviewId;

    private User user;

    private Project project;

    private String content;

    private Integer star;
}
