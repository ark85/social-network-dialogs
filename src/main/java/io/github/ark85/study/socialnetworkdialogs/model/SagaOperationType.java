package io.github.ark85.study.socialnetworkdialogs.model;

import com.fasterxml.jackson.annotation.JsonValue;
import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum SagaOperationType {
    SEND("send"),
    READ("read");

    @JsonValue
    private final String operationType;
}
