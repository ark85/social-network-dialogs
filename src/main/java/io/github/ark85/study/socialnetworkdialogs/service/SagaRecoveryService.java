package io.github.ark85.study.socialnetworkdialogs.service;

import feign.FeignException;
import io.github.ark85.study.socialnetworkdialogs.configuration.JwtAuthenticationFilter;
import io.github.ark85.study.socialnetworkdialogs.model.SagaEntry;
import io.github.ark85.study.socialnetworkdialogs.model.SagaOperationType;
import io.github.ark85.study.socialnetworkdialogs.model.SagaStatus;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
@AllArgsConstructor
@Slf4j
public class SagaRecoveryService {

    private final SagaService sagaService;
    private final JwtService jwtService;

    @Scheduled(fixedDelayString = "${saga.recovery-interval}")
    public void retryIncompleteSagas() {
        try {
            String authorization = JwtAuthenticationFilter.BEARER_PREFIX + jwtService.generateToken("saga-recovery");
            SagaEntry sagaEntry = sagaService.takeSagaForRetry();
            while (sagaEntry != null) {
                finishSaga(sagaEntry, authorization);
                sagaEntry = sagaService.takeSagaForRetry();
            }
        } catch (RuntimeException exception) {
            log.error("Stopped saga retry until the next run", exception);
        }
    }

    private void finishSaga(SagaEntry sagaEntry, String authorization) {
        if (sagaEntry.getStatus() == SagaStatus.COMPENSATING) {
            sagaService.compensateSaga(sagaEntry.getOperationId(), authorization);
            return;
        }
        try {
            sagaService.applySaga(
                    sagaEntry.getOperationId(),
                    sagaEntry.getUserId(),
                    sagaEntry.getUnreadMessagesChange(),
                    authorization
            );
        } catch (FeignException exception) {
            if (sagaEntry.getOperationType() == SagaOperationType.SEND) {
                throw exception;
            }
            log.error("Failed to apply read saga {}", sagaEntry.getOperationId(), exception);
            sagaService.compensateSaga(sagaEntry.getOperationId(), authorization);
        }
    }
}
