package com.sirius.DevMate.repository.project;

import com.sirius.DevMate.domain.project.Project;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ProjectRepository {
    private final EntityManager em;

    public Project findById(Long id) {
        return em.find(Project.class, id);
    }

    public Project lockById(Long id) {
        return em.find(Project.class, id, LockModeType.PESSIMISTIC_WRITE);
    }
}
