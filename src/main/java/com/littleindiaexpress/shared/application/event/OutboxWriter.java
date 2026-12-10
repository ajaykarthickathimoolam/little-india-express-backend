package com.littleindiaexpress.shared.application.event;

import com.littleindiaexpress.shared.kernel.domain.DomainEvent;

public interface OutboxWriter {

    void append(DomainEvent event, String aggregateType, String aggregateId);
}
