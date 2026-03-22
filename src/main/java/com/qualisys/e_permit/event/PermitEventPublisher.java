package com.qualisys.e_permit.event;

import com.qualisys.e_permit.model.PermitCreatedEvent;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class PermitEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public PermitEventPublisher(RabbitTemplate rabbitTemplate) {
        this.rabbitTemplate = rabbitTemplate;
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onPermitCreated(PermitCreatedEvent event) {
        rabbitTemplate.convertAndSend("permit.exchange", "permit.created", event);
    }
}
