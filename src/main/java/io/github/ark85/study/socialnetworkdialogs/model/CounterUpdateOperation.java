package io.github.ark85.study.socialnetworkdialogs.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CounterUpdateOperation {
    ADD("add");

    private final String operationName;
}
