package com.sirius.DevMate.controller.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReviewContentDto(
        @NotNull @Min(1) @Max(5) Integer star,
        @NotBlank @Size(min = 10, max = 200) String content
) {
}
