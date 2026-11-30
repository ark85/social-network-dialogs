package io.github.ark85.study.socialnetworkdialogs.client;

import io.github.ark85.study.socialnetworkdialogs.model.api.request.CounterOperationRequest;
import jakarta.validation.Valid;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "counter-client", url = "${social-network.counters.url}")
public interface CounterClient {

    @PostMapping("/operations")
    ResponseEntity<Void> applyCounterOperation(
            @RequestBody @Valid CounterOperationRequest counterOperationRequest);

    @PostMapping(path = "/operations/{operationId}/compensate")
    ResponseEntity<Void> compensateCounterOperation(@PathVariable String operationId);
}
