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
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "project")
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Project extends BaseTimeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Long projectId;

    @Column(nullable = false, length = 20)
    private String title;

    @Column(nullable = false, length = 300)
    private String shortDescription; // 간단 설명

    @Column(nullable = false)
    private Integer recruitSize; // 모집인원

    @Column(nullable = false)
    private Integer currentSize;

    private LocalDate startDate;
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CollaborateStyle collaborateStyle;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private Regions preferredRegion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SkillLevel projectLevel;

    @Enumerated(EnumType.STRING)
    @Column(name = "project_status", nullable = false, length = 30)
    private ProjectStatus projectStatus;

    @Column(nullable = false)
    private Integer backendMembers;

    @Column(nullable = false)
    private Integer currentBackend;

    @Column(nullable = false)
    private Integer frontendMembers;

    @Column(nullable = false)
    private Integer currentFrontend;

    @Column(nullable = false)
    private Integer designMembers;

    @Column(nullable = false)
    private Integer currentDesign;

    @Column(nullable = false)
    private Integer pmMembers;

    @Column(nullable = false)
    private Integer currentPm;

    @PrePersist void prePersist() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
        updatedAt = createdAt;
    }
    @PreUpdate void preUpdate() { updatedAt = Instant.now(); }

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY, orphanRemoval = true) @Builder.Default
    private List<Membership> memberships = new ArrayList<>();

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY, orphanRemoval = true)
    @Builder.Default
    private List<Application> applications = new ArrayList<>();

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY) @Builder.Default
    private List<Review> reviews = new ArrayList<>();

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY, orphanRemoval = true) @Builder.Default
    private List<TodoList> todoLists = new ArrayList<>();

    @OneToMany(mappedBy = "project", fetch = FetchType.LAZY, orphanRemoval = true) @Builder.Default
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
