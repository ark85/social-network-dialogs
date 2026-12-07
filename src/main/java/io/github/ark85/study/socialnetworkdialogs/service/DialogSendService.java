package io.github.ark85.study.socialnetworkdialogs.service;

import io.github.ark85.study.socialnetworkdialogs.client.CounterClient;
import io.github.ark85.study.socialnetworkdialogs.model.CounterName;
import io.github.ark85.study.socialnetworkdialogs.model.CounterUpdateOperation;
import io.github.ark85.study.socialnetworkdialogs.model.DialogMessage;
import io.github.ark85.study.socialnetworkdialogs.model.api.request.CounterOperationRequest;
import io.github.ark85.study.socialnetworkdialogs.repository.DialogRepository;
import io.github.ark85.study.socialnetworkdialogs.repository.SagaRepository;
import io.github.ark85.study.socialnetworkdialogs.utils.DialogUtils;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@AllArgsConstructor
@Slf4j
public class DialogSendService {

    private final DialogRepository dialogRepository;
    private final SagaRepository sagaRepository;
    private final CounterClient counterClient;

    public UUID sendMessage(UUID fromUserId, UUID toUserId, String text, String authorization) {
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
            compensateSend(messageId, authorization);
            throw exception;
        }
        sagaRepository.markSagaCompleted(messageId);
        return messageId;
    }

    private void compensateSend(UUID messageId, String authorization) {
        sagaRepository.markSagaCompensating(messageId);
        try {
            counterClient.compensateCounterOperation(messageId.toString(), authorization);
        } catch (RuntimeException exception) {
            log.error("Failed to compensate unread counter for message {}", messageId, exception);
            return;
        }
        sagaRepository.markSagaCompleted(messageId);
    }
}
