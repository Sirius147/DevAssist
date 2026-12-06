package com.sirius.DevMate.domain.user;

import com.sirius.DevMate.domain.common.user.StackType;
import lombok.*;

@Getter @Setter
@NoArgsConstructor @AllArgsConstructor @Builder
public class Stack {
    private Long stackId;

    private String stackName;

    private StackType stackType;

    private User user;
}
