package io.github.ark85.study.socialnetworkdialogs.service;

import io.github.ark85.study.socialnetworkdialogs.client.CounterClient;
import io.github.ark85.study.socialnetworkdialogs.model.CounterName;
import io.github.ark85.study.socialnetworkdialogs.model.CounterUpdateOperation;
import io.github.ark85.study.socialnetworkdialogs.model.DialogMessage;
import io.github.ark85.study.socialnetworkdialogs.model.DialogReadResult;
import io.github.ark85.study.socialnetworkdialogs.model.api.request.CounterOperationRequest;
import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageGetResponse;
import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageSendResponse;
import io.github.ark85.study.socialnetworkdialogs.repository.DialogRepository;
import io.github.ark85.study.socialnetworkdialogs.repository.SagaRepository;
import io.github.ark85.study.socialnetworkdialogs.utils.DialogUtils;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
@Validated
@Slf4j
public class DialogService {

    private final DialogRepository dialogRepository;
    private final SagaRepository sagaRepository;
    private final CounterClient counterClient;

    public DialogMessageSendResponse sendMessage(UUID fromUserId, UUID toUserId, String text, String authorization) {
        UUID dialogId = DialogUtils.generateDialogId(fromUserId, toUserId);
        DialogMessage dialogMessage = new DialogMessage(
                null, dialogId, fromUserId, toUserId, text, LocalDateTime.now());
        UUID messageId = dialogRepository.createDialogMessage(dialogMessage);
        try {
            counterClient.applyCounterOperation(
                    new CounterOperationRequest(
                            messageId.toString(),
                            CounterName.UNREAD_MESSAGES.getCounterName(),
                            toUserId.toString(),
                            CounterUpdateOperation.ADD.getOperationName(),
                            1L
                    ),
                    authorization
            );
        } catch (RuntimeException exception) {
            log.error("Failed to apply unread counter for message {}", messageId, exception);
            return new DialogMessageSendResponse(messageId);
        }
        sagaRepository.markSagaCompleted(messageId);
        return new DialogMessageSendResponse(messageId);
    }

    public void readDialog(UUID readerUserId, UUID otherUserId, String authorization) {
        UUID dialogId = DialogUtils.generateDialogId(readerUserId, otherUserId);
        DialogReadResult dialogReadResult = dialogRepository.markDialogRead(
                readerUserId, dialogId, LocalDateTime.now());
        if (dialogReadResult.getUnreadCount() == null || dialogReadResult.getUnreadCount() == 0) {
            return;
        }
        try {
            counterClient.applyCounterOperation(
                    new CounterOperationRequest(
                            dialogReadResult.getOperationId().toString(),
                            CounterName.UNREAD_MESSAGES.getCounterName(),
                            readerUserId.toString(),
                            CounterUpdateOperation.ADD.getOperationName(),
                            -dialogReadResult.getUnreadCount()
                    ),
                    authorization
            );
        } catch (RuntimeException exception) {
            log.error("Failed to apply unread counter for read {}", dialogReadResult.getOperationId(), exception);
            compensateRead(dialogReadResult.getOperationId(), authorization);
            throw exception;
        }
        sagaRepository.markSagaCompleted(dialogReadResult.getOperationId());
    }

    public List<DialogMessageGetResponse> getDialogMessages(UUID fromUserId, UUID toUserId) {
        UUID dialogId = DialogUtils.generateDialogId(fromUserId, toUserId);
        return dialogRepository.getDialogMessages(dialogId).stream().map(DialogMessageGetResponse::new).toList();
    }

    private void compensateRead(UUID operationId, String authorization) {
        sagaRepository.markSagaCompensating(operationId);
        try {
            counterClient.compensateCounterOperation(operationId.toString(), authorization);
        } catch (RuntimeException exception) {
            log.error("Failed to compensate unread counter for read {}", operationId, exception);
            return;
        }
        sagaRepository.markSagaCompleted(operationId);
    }
}
