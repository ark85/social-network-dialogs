package io.github.ark85.study.socialnetworkdialogs.model;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SagaStatus {
    PENDING("pending"),
    COMPENSATING("compensating");

    @JsonValue
    private final String status;
}
