package io.github.ark85.study.socialnetworkdialogs.model;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum CounterName {
    UNREAD_MESSAGES("unread-messages");

    private final String counterName;
}
