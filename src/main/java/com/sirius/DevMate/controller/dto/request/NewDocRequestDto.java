package com.sirius.DevMate.controller.dto.request;

import com.sirius.DevMate.domain.common.project.RequestMethod;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record NewDocRequestDto(
        @Size(max = 30) String name,
        @NotNull RequestMethod method,
        @NotBlank String path,
        String responseExample,
        String parameter
) {
}
