package com.app.files.kafka;

import com.app.files.service.FileService;
import com.app.platform.messaging.kafka.consumer.EventPayloads;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AttachmentEventListener {

    public static final String CONFIRMED_TOPIC = "ai_workbench.attachment.confirmed";
    public static final String DELETED_TOPIC = "ai_workbench.attachment.deleted";

    private final FileService fileService;

    public AttachmentEventListener(FileService fileService) {
        this.fileService = fileService;
    }

    @KafkaListener(topics = CONFIRMED_TOPIC, groupId = "file_service")
    public void onConfirmed(String payload) {
        AttachmentEvent event = EventPayloads.parse(payload, AttachmentEvent.class);
        if (event == null) {
            return;
        }
        boolean confirmed = fileService.confirmByPath(event.path());
        if (!confirmed) {
            log.warn("Confirmed event for unknown file path={}", event.path());
        }
    }

    @KafkaListener(topics = DELETED_TOPIC, groupId = "file_service")
    public void onDeleted(String payload) {
        AttachmentEvent event = EventPayloads.parse(payload, AttachmentEvent.class);
        if (event == null) {
            return;
        }
        boolean deleted = fileService.deleteByPath(event.path());
        if (!deleted) {
            log.info("Deleted event for already absent file path={}", event.path());
        }
    }
}
