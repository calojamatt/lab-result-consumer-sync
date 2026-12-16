package com.dyts.lrcs.infrastructure.events.consumer.amazonsqs;

import com.dyts.lrcs.dtos.UserSynchronizationDto;
import com.dyts.lrcs.managers.UserSynchronizationManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;

import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_SOURCE;
import static com.dyts.lrcs.fixtures.UserFixtures.SOURCE;
import static com.dyts.lrcs.fixtures.UserFixtures.dto;
import static com.dyts.lrcs.fixtures.UserFixtures.json;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class UserSynchronizationConsumerListenerTest {

    /** Field filled from {@code lab-result.sync.source} in the application. */
    private static final String LOCATION_SOURCE_FIELD = "locationSource";

    @Mock
    private UserSynchronizationManager userSynchronizationManager;

    @InjectMocks
    private UserSynchronizationConsumerListener listener;

    @Test
    void messageFromThisLocationIsSynchronized() {
        ReflectionTestUtils.setField(listener, LOCATION_SOURCE_FIELD, SOURCE);
        UserSynchronizationDto message = dto();

        listener.readMessages(json(message));

        verify(userSynchronizationManager).usersToSynchronize(Collections.singletonList(message));
    }

    @Test
    void messageFromAnotherLocationIsIgnored() {
        ReflectionTestUtils.setField(listener, LOCATION_SOURCE_FIELD, OTHER_SOURCE);

        listener.readMessages(json(dto()));

        verifyNoInteractions(userSynchronizationManager);
    }
}
