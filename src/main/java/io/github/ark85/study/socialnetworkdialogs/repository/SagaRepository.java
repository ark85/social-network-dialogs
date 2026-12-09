package io.github.ark85.study.socialnetworkdialogs.repository;

import io.github.ark85.study.socialnetworkdialogs.model.SagaEntry;
import io.github.ark85.study.socialnetworkdialogs.model.SagaStatus;
import io.tarantool.client.box.TarantoolBoxClient;
import io.tarantool.mapping.TarantoolResponse;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
@AllArgsConstructor
public class SagaRepository {

    private final TarantoolBoxClient tarantoolClient;

    public SagaStatus markSagaCompensating(UUID operationId) {
        return callSagaFunction("saga_mark_compensating", List.of(operationId));
    }

    public void completeSaga(UUID operationId) {
        callSagaFunction("saga_complete", List.of(operationId));
    }

    public void completeSagaCompensation(UUID operationId) {
        callSagaFunction("saga_complete_compensation", List.of(operationId));
    }

    public SagaEntry takeSagaForRetry() {
        TarantoolResponse<List<SagaEntry>> response = this.tarantoolClient
                .call("saga_take_for_retry", List.of(), SagaEntry.class)
                .join();
        List<SagaEntry> sagaEntries = response.get();
        if (sagaEntries == null || sagaEntries.isEmpty() || sagaEntries.getFirst() == null) {
            return null;
        }
        return sagaEntries.getFirst();
    }

    private SagaStatus callSagaFunction(String functionName, List<Object> functionArguments) {
        TarantoolResponse<List<SagaStatus>> response = this.tarantoolClient
                .call(functionName, functionArguments, SagaStatus.class)
                .join();
        List<SagaStatus> statuses = response.get();
        if (statuses == null || statuses.isEmpty() || statuses.getFirst() == null) {
            throw new IllegalStateException(functionName + " returned no status");
        }
        return statuses.getFirst();
    }
}
