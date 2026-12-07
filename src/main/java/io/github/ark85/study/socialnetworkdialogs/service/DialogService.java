package io.github.ark85.study.socialnetworkdialogs.service;

import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageGetResponse;
import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageSendResponse;
import io.github.ark85.study.socialnetworkdialogs.repository.DialogRepository;
import io.github.ark85.study.socialnetworkdialogs.utils.DialogUtils;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;

import java.util.List;
import java.util.UUID;

@Service
@AllArgsConstructor
@Validated
public class DialogService {

    private final DialogRepository dialogRepository;
    private final DialogSendService dialogSendService;

    public DialogMessageSendResponse sendMessage(UUID fromUserId, UUID toUserId, String text, String authorization) {
        return new DialogMessageSendResponse(dialogSendService.sendMessage(fromUserId, toUserId, text, authorization));
    }

    public List<DialogMessageGetResponse> getDialogMessages(UUID fromUserId, UUID toUserId) {
        UUID dialogId = DialogUtils.generateDialogId(fromUserId, toUserId);
        return dialogRepository.getDialogMessages(dialogId).stream().map(DialogMessageGetResponse::new).toList();
    }
}
