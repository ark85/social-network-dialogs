package io.github.ark85.study.socialnetworkdialogs.model.api.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CounterOperationRequest {
    @NotBlank
    private String operationId;

    @NotEmpty
    @Valid
    private List<CounterUpdateRequest> updates;
}
