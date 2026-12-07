package io.github.ark85.study.socialnetworkdialogs.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DialogReadResult {
    private UUID operationId;
    private Long unreadCount;
}
