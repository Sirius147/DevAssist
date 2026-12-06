package com.sirius.DevMate.domain.project;

import com.sirius.DevMate.domain.common.BaseTimeEntity;
import com.sirius.DevMate.domain.common.project.CollaborateStyle;
import com.sirius.DevMate.domain.common.project.ProjectStatus;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.common.user.Regions;
import com.sirius.DevMate.domain.common.user.SkillLevel;
import com.sirius.DevMate.domain.join.Application;
import com.sirius.DevMate.domain.join.Membership;
import com.sirius.DevMate.domain.join.Review;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Project extends BaseTimeEntity {

    private Long projectId;

    private String title;

    private String shortDescription; // 간단 설명

    private Integer recruitSize; // 모집인원

    private Integer currentSize;

    private LocalDate startDate;
    private LocalDate endDate;

    private CollaborateStyle collaborateStyle;

    private Regions preferredRegion;

    private SkillLevel projectLevel;

    private ProjectStatus projectStatus;

    private Integer backendMembers;

    private Integer currentBackend;

    private Integer frontendMembers;

    private Integer currentFrontend;

    private Integer designMembers;

    private Integer currentDesign;

    private Integer pmMembers;

    private Integer currentPm;

     @Builder.Default
    private List<Membership> memberships = new ArrayList<>();

    @Builder.Default
    private List<Application> applications = new ArrayList<>();

     @Builder.Default
    private List<Review> reviews = new ArrayList<>();

     @Builder.Default
    private List<TodoList> todoLists = new ArrayList<>();

     @Builder.Default
    private List<Doc> docs = new ArrayList<>();

    public void addApprovedMember(Position position) {
        switch (position) {
            case BACKEND -> currentBackend++;
            case FRONTEND -> currentFrontend++;
            case DESIGN -> currentDesign++;
            case PM -> currentPm++;
        }
        currentSize++;
    }

    public void changeProjectStatus(ProjectStatus projectStatus) {
        this.projectStatus = projectStatus;
    }

    public void completeProject() {
        this.projectStatus = ProjectStatus.COMPLETED;
    }

}
