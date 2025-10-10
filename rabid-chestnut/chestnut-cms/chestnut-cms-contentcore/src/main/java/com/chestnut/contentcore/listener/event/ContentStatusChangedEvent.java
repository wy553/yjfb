package com.chestnut.contentcore.listener.event;

import org.springframework.context.ApplicationEvent;

public class ContentStatusChangedEvent extends ApplicationEvent {
    private final Long contentId;
    private final int status;

    public ContentStatusChangedEvent(Object source, Long contentId, int status) {
        super(source);
        this.contentId = contentId;
        this.status = status;
    }

    public Long getContentId() {
        return contentId;
    }

    public int getStatus() {
        return status;
    }
} 