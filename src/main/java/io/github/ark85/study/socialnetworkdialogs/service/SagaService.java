package io.github.ark85.study.socialnetworkdialogs.service;

import io.github.ark85.study.socialnetworkdialogs.client.CounterClient;
import io.github.ark85.study.socialnetworkdialogs.model.CounterName;
import io.github.ark85.study.socialnetworkdialogs.model.CounterUpdateOperation;
import io.github.ark85.study.socialnetworkdialogs.model.SagaEntry;
import io.github.ark85.study.socialnetworkdialogs.model.SagaStatus;
import io.github.ark85.study.socialnetworkdialogs.model.api.request.CounterOperationRequest;
import io.github.ark85.study.socialnetworkdialogs.repository.SagaRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class SagaService {

    private final SagaRepository sagaRepository;
    private final CounterClient counterClient;

    public SagaEntry takeSagaForRetry() {
        return sagaRepository.takeSagaForRetry();
    }

    public void applySaga(UUID operationId, UUID userId, long unreadMessagesChange, String authorization) {
        counterClient.applyCounterOperation(
                new CounterOperationRequest(
                        operationId.toString(),
                        CounterName.UNREAD_MESSAGES.getCounterName(),
                        userId.toString(),
                        CounterUpdateOperation.ADD.getOperationName(),
                        unreadMessagesChange
                ),
                authorization
        );
        sagaRepository.completeSaga(operationId);
    }

    public void compensateSaga(UUID operationId, String authorization) {
        SagaStatus status = sagaRepository.markSagaCompensating(operationId);
        if (status != SagaStatus.COMPENSATING) {
            log.info("Skipping compensation for saga {} with status {}", operationId, status);
            return;
        }
        try {
            counterClient.compensateCounterOperation(operationId.toString(), authorization);
        } catch (RuntimeException exception) {
            log.error("Failed to compensate saga {}", operationId, exception);
            throw exception;
        }
        sagaRepository.completeSagaCompensation(operationId);
    }
}
