package com.sirius.DevMate.controller;

import com.sirius.DevMate.controller.dto.response.ProjectTeamMemberDto;
import com.sirius.DevMate.controller.dto.response.PublicMemberDto;
import com.sirius.DevMate.repository.project.ProjectRepository;
import com.sirius.DevMate.repository.user.MemberDirectoryMapper;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Tag(name = "멤버 탐색")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequiredArgsConstructor
public class MemberDirectoryController {
    private final MemberDirectoryMapper directory;
    private final ProjectRepository projects;

    @PostMapping("/members/search")
    public PublicMemberDto search(@Valid @RequestBody EmailSearchRequest request) {
        var matches = directory.exactEmailMatches(request.email());
        if (matches.size() != 1) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "멤버를 찾을 수 없습니다.");
        }
        return matches.getFirst();
    }

    @GetMapping("/members/{userId}")
    public PublicMemberDto profile(@PathVariable long userId) {
        return directory.publicProfile(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "멤버를 찾을 수 없습니다."));
    }

    @GetMapping("/projects/{projectId}/team")
    public List<ProjectTeamMemberDto> team(@PathVariable long projectId) {
        if (projects.findById(projectId) == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "프로젝트를 찾을 수 없습니다.");
        }
        return directory.projectTeam(projectId);
    }

    public record EmailSearchRequest(@NotBlank @Email @Size(max = 100) String email) {
        public EmailSearchRequest {
            if (email != null) {
                email = email.strip();
            }
        }
    }
}
