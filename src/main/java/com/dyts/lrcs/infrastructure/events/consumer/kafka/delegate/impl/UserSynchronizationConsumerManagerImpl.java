/*
 * Development and Technologies Solutions S.A.S - D&TS
 * www.dytssol.com
 *
 * Copyright © 2015 - 2021
 * All right reserved.
 *
 * lab-results
 * EventMessageConsumerManager.java
 */
package com.dyts.lrcs.infrastructure.events.consumer.kafka.delegate.impl;


import com.dyts.lrcs.dtos.UserSynchronizationDto;
import com.dyts.lrcs.infrastructure.events.consumer.kafka.config.EventReceiver;
import com.dyts.lrcs.infrastructure.events.consumer.kafka.config.KafkaConsumer;
import com.dyts.lrcs.managers.UserSynchronizationManager;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;

import javax.annotation.PostConstruct;
import java.util.Collections;

/**
 * Class to manage the message received from kafka topic
 *
 * @author <a href:"carlos.maturana@dytssol.com">Carlos Maturana</a>
 * @version 1.0.1
 * @created 20/06/21 10:02 p. m.
 * @since 1.0.0
 * @deprecated The Kafka consumer path is switched off; users are synchronized through Amazon SQS.
 * Scheduled for removal in a future release (issue #11).
 */
@Deprecated(since = "1.1.0", forRemoval = true)
@Slf4j
@AllArgsConstructor
// @Component
public class UserSynchronizationConsumerManagerImpl implements EventReceiver<UserSynchronizationDto> {

    /** the kafka consumer */
    private final KafkaConsumer<UserSynchronizationDto> dtoKafkaConsumer;

    /** The user synchronization manager to sync data*/
    private final UserSynchronizationManager userSynchronizationManager;

    /**
     * Post construct to subscribe the class to receive events from kafka
     * */
    @PostConstruct
    void init() {
        this.dtoKafkaConsumer.subscribeEventReceiver(this);
    }

    /**
     * receives the message consumed by kafka consumer
     *
     * @param messages the message received
     * */
    @Async
    @Override
    public void receive(UserSynchronizationDto messages) {

        log.debug("[LAB-RESULT-USER-SYNC-PROCESS-CONSUMER] processing messages received. Messages to process [{}]",
                messages);
        userSynchronizationManager.usersToSynchronize(Collections.singletonList(messages));
    }
}
