package io.github.ark85.study.socialnetworkdialogs.model.api.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CounterUpdateRequest {
    @NotBlank
    private String counterName;

    @NotBlank
    private String entityId;

    @NotBlank
    private String operationName;

    @NotNull
    private Long value;
}
