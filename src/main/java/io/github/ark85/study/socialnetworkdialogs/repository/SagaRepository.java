package io.github.ark85.study.socialnetworkdialogs.repository;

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

    public void markSagaCompensating(UUID operationId) {
        callSagaFunction("saga_mark_compensating", operationId);
    }

    public void markSagaCompleted(UUID operationId) {
        callSagaFunction("saga_mark_completed", operationId);
    }

    private void callSagaFunction(String functionName, UUID operationId) {
        TarantoolResponse<List<String>> response = this.tarantoolClient
                .call(functionName, List.of(operationId), String.class)
                .join();
        List<String> statuses = response.get();
        if (statuses == null || statuses.isEmpty() || statuses.getFirst() == null) {
            throw new IllegalStateException(functionName + " returned no status");
        }
    }
}
