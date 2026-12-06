package com.sirius.DevMate.service.rag;

import com.sirius.DevMate.controller.dto.request.KnowledgeDocumentRequest;
import com.sirius.DevMate.controller.dto.response.KnowledgeDocumentDto;
import com.sirius.DevMate.repository.project.KnowledgeDocumentMapper;
import com.sirius.DevMate.service.project.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class KnowledgeDocumentService {
    private final ProjectService projects;
    private final KnowledgeDocumentMapper mapper;

    @Transactional(readOnly = true)
    public List<KnowledgeDocumentDto> list(long projectId) {
        projects.requireParticipant(projectId);
        return mapper.list(projectId);
    }

    public void create(long projectId, KnowledgeDocumentRequest document) {
        projects.requireParticipant(projectId);
        mapper.insert(projectId, document);
    }

    public void update(long projectId, long id, KnowledgeDocumentRequest document) {
        projects.requireParticipant(projectId);
        requireExisting(mapper.update(projectId, id, document));
    }

    public void delete(long projectId, long id) {
        projects.requireParticipant(projectId);
        requireExisting(mapper.delete(projectId, id));
    }

    private void requireExisting(int affectedRows) {
        if (affectedRows == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "프로젝트 자료를 찾을 수 없습니다.");
        }
    }
}
