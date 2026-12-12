package io.github.ark85.study.socialnetworkdialogs.controller;

import io.github.ark85.study.socialnetworkdialogs.configuration.JwtAuthenticationFilter;
import io.github.ark85.study.socialnetworkdialogs.model.api.request.DialogMessageSendRequest;
import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageGetResponse;
import io.github.ark85.study.socialnetworkdialogs.model.api.response.DialogMessageSendResponse;
import io.github.ark85.study.socialnetworkdialogs.service.DialogService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(path = "/dialog")
@Validated
@AllArgsConstructor
public class DialogController {

    private final DialogService dialogService;

    @PostMapping(path = "/{userId}/send")
    public ResponseEntity<DialogMessageSendResponse> sendMessage(
            @PathVariable UUID userId, @RequestBody @Valid DialogMessageSendRequest dialogMessageSendRequest,
            Authentication authentication, @RequestHeader(JwtAuthenticationFilter.HEADER_NAME) String authorization) {
        return ResponseEntity.ok(dialogService.sendMessage(
                UUID.fromString(authentication.getName()), userId, dialogMessageSendRequest.getText(), authorization));
    }

    @PostMapping(path = "/{userId}/read")
    public ResponseEntity<Void> readDialog(
            @PathVariable UUID userId, Authentication authentication,
            @RequestHeader(JwtAuthenticationFilter.HEADER_NAME) String authorization) {
        dialogService.readDialog(UUID.fromString(authentication.getName()), userId, authorization);
        return ResponseEntity.ok().build();
    }

    @GetMapping(path = "/{userId}/list")
    public ResponseEntity<List<DialogMessageGetResponse>> getMessages(
            @PathVariable UUID userId, Authentication authentication) {
        return ResponseEntity.ok(dialogService.getDialogMessages(UUID.fromString(authentication.getName()), userId));
    }
}
