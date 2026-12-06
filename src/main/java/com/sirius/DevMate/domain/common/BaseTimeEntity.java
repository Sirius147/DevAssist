package com.sirius.DevMate.domain.common;

import lombok.Getter;

import java.time.Instant;

@Getter
public abstract class BaseTimeEntity {
    protected Instant createdAt;
    protected Instant updatedAt;
}
