package com.sirius.DevMate.domain.project;

import com.sirius.DevMate.domain.common.BaseTimeEntity;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.project.Priority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TodoList extends BaseTimeEntity {

    private Long toDoListId;

    private Project project;

    private String title;

    private Position position;

    private String content;

    private Priority priority;

    private LocalDate startDate;

    private LocalDate endDate;

    private boolean done;

    public void changeTitle(Object title) {
        this.title = (String) title;
    }

    public void changePosition(Position position) {
        this.position = position;
    }

    public void changeContent(String content) {
        this.content = content;
    }

    public void changePriority(Priority priority) {
        this.priority = priority;
    }

    public void changeStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public void changeEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public void changeDone(Boolean done) {
        this.done = done;
    }
}
