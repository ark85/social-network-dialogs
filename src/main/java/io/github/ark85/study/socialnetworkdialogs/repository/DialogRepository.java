package io.github.ark85.study.socialnetworkdialogs.repository;

import io.github.ark85.study.socialnetworkdialogs.model.DialogMessage;
import io.github.ark85.study.socialnetworkdialogs.model.DialogReadResult;
import io.tarantool.client.box.TarantoolBoxClient;
import io.tarantool.mapping.TarantoolResponse;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
@AllArgsConstructor
public class DialogRepository {

    private final TarantoolBoxClient tarantoolClient;

    public UUID createDialogMessage(UUID dialogId, UUID fromUserId, UUID toUserId, String text) {
        TarantoolResponse<List<UUID>> response = this.tarantoolClient
                .call("dialog_send", List.of(dialogId, fromUserId, toUserId, text), UUID.class)
                .join();
        List<UUID> messageIds = response.get();
        if (messageIds == null || messageIds.isEmpty() || messageIds.getFirst() == null) {
            throw new IllegalStateException("dialog_send returned no message id");
        }
        return messageIds.getFirst();
    }

    public DialogReadResult markDialogRead(UUID readerUserId, UUID dialogId) {
        TarantoolResponse<List<DialogReadResult>> response = this.tarantoolClient
                .call("dialog_read", List.of(readerUserId, dialogId), DialogReadResult.class)
                .join();
        List<DialogReadResult> readResults = response.get();
        if (readResults == null || readResults.isEmpty() || readResults.getFirst() == null) {
            throw new IllegalStateException("dialog_read returned no result");
        }
        return readResults.getFirst();
    }

    public List<DialogMessage> getDialogMessages(UUID dialogId) {
        TarantoolResponse<List<DialogMessage>> response = this.tarantoolClient
                .call("dialog_list", List.of(dialogId), DialogMessage.class)
                .join();
        List<DialogMessage> messages = response.get();
        if (messages == null) {
            return List.of();
        }
        return messages;
    }
}
