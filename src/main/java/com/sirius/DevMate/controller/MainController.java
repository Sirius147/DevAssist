package com.sirius.DevMate.controller;

import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

import com.sirius.DevMate.config.security.controller.dto.response.NicknameAvailableResponseDto;
import com.sirius.DevMate.controller.dto.request.NewProjectDto;
import com.sirius.DevMate.controller.dto.request.PageRequestDto;
import com.sirius.DevMate.controller.dto.request.ProjectSearchRequestDto;
import com.sirius.DevMate.controller.dto.request.UpdateProfileDto;
import com.sirius.DevMate.controller.dto.response.*;
import com.sirius.DevMate.domain.common.project.Position;
import com.sirius.DevMate.domain.project.Project;
import com.sirius.DevMate.exception.UserNotFound;
import com.sirius.DevMate.exception.ProjectException;
import com.sirius.DevMate.service.join.ApplicationService;
import com.sirius.DevMate.service.project.ProjectService;
import com.sirius.DevMate.service.user.UserService;
import com.sirius.DevMate.service.user.NotificationService;
import com.sirius.DevMate.repository.user.NotificationInboxMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@Tag(name = "모집과 프로필")
@SecurityRequirement(name = "bearerAuth")
@Controller
@RequiredArgsConstructor
@RequestMapping("/main")
public class MainController {


    private final ProjectService projectService;
    private final UserService userService;
    private final ApplicationService applicationService;
    private final NotificationService notificationService;

    @ResponseBody
    @GetMapping
    public MainResponseDto mainPage(@RequestParam Integer page) throws UserNotFound {
        return new MainResponseDto(
                projectService.showAllProjects(new PageRequestDto(page, "updatedAt")),
                userService.notifyUserNotifications());
    }

    @ResponseBody
    @PostMapping("/projects")
    public PageList<AllProjectsResponseDto> searchProject(@RequestBody ProjectSearchRequestDto projectSearchRequestDto) {
        return projectService.searchProject(projectSearchRequestDto);
    }

    @ResponseBody
    @GetMapping("/apply/{projectId}")
    public ApplicationService.ApplicationEligibility applyPage(@PathVariable("projectId") Long projectId) {
        return applicationService.eligibility(projectId);
    }

    @PostMapping("/apply/{projectId}")
    public ResponseEntity<?> applyProject(@PathVariable("projectId") Long projectId,
                                         @RequestParam Position position,
                                         @RequestParam String content) {
        try {
            applicationService.newApplication(projectId, position, content);
            return ResponseEntity.ok().build();
        } catch (ResponseStatusException error) {
            if (error.getStatusCode() == HttpStatus.CONFLICT) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", error.getReason()));
            }
            throw error;
        }
    }

    @ResponseBody
    @GetMapping("/my-page")
    public MyPageDto myPage() throws UserNotFound {
        return userService.getMyPage();
    }

    @PostMapping("/my-page")
    public ResponseEntity<NicknameAvailableResponseDto> checkNickname(@RequestParam String newNickname) {
        if (userService.isNickNameAvailable(newNickname)) {
            return ResponseEntity.status(HttpStatus.OK)
                    .body(new NicknameAvailableResponseDto(true));
        } else {
            return ResponseEntity.status(HttpStatus.OK)
                    .body(new NicknameAvailableResponseDto(false));
        }
    }

    @PatchMapping("/my-page")
    public ResponseEntity<?> updateProfile(@Valid @RequestBody UpdateProfileDto updateProfileDto) throws UserNotFound {
        try {
            userService.setProfile(updateProfileDto);
            return ResponseEntity.noContent().build();
        } catch (DuplicateKeyException error) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Map.of("message", "이미 사용 중인 닉네임입니다. 다른 닉네임을 입력해 주세요."));
        }
    }

    @DeleteMapping("/my-page")
    public ResponseEntity<Void> withdrawal() throws UserNotFound {
        userService.withdrawal();
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    @ResponseBody
    @GetMapping("/notifications")
    public PageList<NotificationDto> notifications() throws UserNotFound {
        return userService.getNotification();
    }


    @ResponseBody
    @GetMapping("/notifications/inbox")
    public PageList<NotificationInboxMapper.InboxNotification> notificationInbox(@RequestParam(defaultValue = "0") int page) {
        return notificationService.inbox(page);
    }

    @ResponseBody
    @GetMapping("/notifications/unread")
    public Map<String, Boolean> unreadNotifications() {
        return Map.of("unread", notificationService.hasUnread());
    }

    @PatchMapping("/notifications/{notificationId}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readNotification(@PathVariable long notificationId) {
        notificationService.read(notificationId);
    }

    @GetMapping("/new-project")
    public ResponseEntity<Void> newProject() {
        return new ResponseEntity<>(HttpStatus.OK);
    }

    @PostMapping("/new-project")
    public ResponseEntity<Void> makeProject(@Valid @RequestBody NewProjectDto newProjectDto) throws UserNotFound, ProjectException {
        projectService.newProject(newProjectDto);
        return new ResponseEntity<>(HttpStatus.OK);
    }


}
