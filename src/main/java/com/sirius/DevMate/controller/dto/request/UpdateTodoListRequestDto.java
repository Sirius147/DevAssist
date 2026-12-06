package com.sirius.DevMate.controller.dto.request;

import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.project.Priority;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor @AllArgsConstructor
public class UpdateTodoListRequestDto {
    @Size(max = 30)
    private String title;
    private Position position;
    @Size(min = 5, max = 300)
    private String content;
    private Priority priority;
    private LocalDate startDate;
    private LocalDate endDate;
    private Boolean done;

}
