package io.github.ark85.study.socialnetworkdialogs.client;

import io.github.ark85.study.socialnetworkdialogs.model.api.request.CounterOperationRequest;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "counter-client", url = "${social-network.counters.url}")
public interface CounterClient {

    @PostMapping("/counter/operations")
    ResponseEntity<Void> applyCounterOperation(
            @RequestBody @Valid CounterOperationRequest counterOperationRequest,
            @RequestHeader("Authorization") String authorization);

    @PostMapping(path = "/counter/operations/{operationId}/compensate")
    ResponseEntity<Void> compensateCounterOperation(@PathVariable String operationId,
                                                    @RequestHeader("Authorization") String authorization);
}
