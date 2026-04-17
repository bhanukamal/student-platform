package com.studentplatform.backend.controller;

import com.studentplatform.backend.websocket.CodeSyncMessage;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class CollaborationController {

    private final SimpMessagingTemplate messagingTemplate;

    public CollaborationController(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/collab.sync")
    public void sync(CodeSyncMessage message) {
        if (message.getProjectId() == null || message.getProjectId().isBlank()) {
            return;
        }

        messagingTemplate.convertAndSend(
                "/topic/projects/" + message.getProjectId(),
                message
        );
    }
}
