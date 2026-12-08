package io.github.ark85.study.socialnetworkdialogs.service;

import feign.FeignException;
import io.github.ark85.study.socialnetworkdialogs.model.DialogMessage;
import io.github.ark85.study.socialnetworkdialogs.model.DialogReadResult;
import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageGetResponse;
import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageSendResponse;
import io.github.ark85.study.socialnetworkdialogs.repository.DialogRepository;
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
    private final SagaService sagaService;

    public DialogMessageSendResponse sendMessage(UUID fromUserId, UUID toUserId, String text, String authorization) {
        UUID dialogId = DialogUtils.generateDialogId(fromUserId, toUserId);
        DialogMessage dialogMessage = new DialogMessage(
                null, dialogId, fromUserId, toUserId, text, LocalDateTime.now());
        UUID messageId = dialogRepository.createDialogMessage(dialogMessage);
        try {
            sagaService.applySaga(messageId, toUserId, 1L, authorization);
        } catch (FeignException exception) {
            log.error("Failed to apply unread counter for message {}", messageId, exception);
        }
        return new DialogMessageSendResponse(messageId);
    }

    public void readDialog(UUID readerUserId, UUID otherUserId, String authorization) {
        UUID dialogId = DialogUtils.generateDialogId(readerUserId, otherUserId);
        DialogReadResult dialogReadResult = dialogRepository.markDialogRead(
                readerUserId, dialogId, LocalDateTime.now());
        if (dialogReadResult.getUnreadCount() == 0) {
            return;
        }
        try {
            sagaService.applySaga(
                    dialogReadResult.getOperationId(),
                    readerUserId,
                    -dialogReadResult.getUnreadCount(),
                    authorization
            );
        } catch (FeignException exception) {
            log.error("Failed to apply unread counter for read {}", dialogReadResult.getOperationId(), exception);
            sagaService.compensateSaga(dialogReadResult.getOperationId(), authorization);
            throw exception;
        }
    }

    public List<DialogMessageGetResponse> getDialogMessages(UUID fromUserId, UUID toUserId) {
        UUID dialogId = DialogUtils.generateDialogId(fromUserId, toUserId);
        return dialogRepository.getDialogMessages(dialogId).stream().map(DialogMessageGetResponse::new).toList();
    }
}
