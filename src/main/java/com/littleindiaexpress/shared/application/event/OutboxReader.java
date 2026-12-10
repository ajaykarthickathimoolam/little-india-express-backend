package com.littleindiaexpress.shared.application.event;

import java.util.List;
import java.util.UUID;

public interface OutboxReader {

    List<OutboxMessage> claimUnpublished(int limit);

    void markPublished(UUID eventId);
}
