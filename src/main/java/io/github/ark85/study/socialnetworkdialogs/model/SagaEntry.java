package io.github.ark85.study.socialnetworkdialogs.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SagaEntry {
    private UUID operationId;
    private SagaOperationType operationType;
    private SagaStatus status;
    private UUID userId;
    private long unreadMessagesChange;
}
