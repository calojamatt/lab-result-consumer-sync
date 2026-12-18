package com.dyts.lrcs.infrastructure.database.postgres.services.impl;

import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersSynchronization;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserSynchronizationRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.SYNCHRONIZED_STATE;
import static com.dyts.lrcs.fixtures.UserFixtures.synchronization;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsersSynchronizationServiceImplTest {

    @Mock
    private UserSynchronizationRepository repository;

    @InjectMocks
    private UsersSynchronizationServiceImpl service;

    @Test
    void saveAllMarksEveryUserSynchronizedBeforeSaving() {
        List<UsersSynchronization> users = Arrays.asList(synchronization(DNI), synchronization(OTHER_DNI));
        when(repository.saveAll(users)).thenAnswer(invocation -> {
            List<UsersSynchronization> saved = invocation.getArgument(0);
            assertThat(saved).extracting(UsersSynchronization::getState)
                    .containsOnly(SYNCHRONIZED_STATE);
            return saved;
        });

        List<UsersSynchronization> result = service.saveAll(users);

        assertThat(result).isSameAs(users);
        verify(repository).saveAll(users);
    }

    @Test
    void saveFlushesImmediately() {
        UsersSynchronization user = synchronization();

        service.save(user);

        verify(repository).saveAndFlush(user);
    }

    @Test
    void updateSavesAndFlushes() {
        UsersSynchronization user = synchronization();

        service.update(user);

        verify(repository).saveAndFlush(user);
    }

    @Test
    void deleteDelegatesToRepository() {
        UsersSynchronization user = synchronization();

        service.delete(user);

        verify(repository).delete(user);
    }

    @Test
    void findByIdReturnsTheUserWhenPresent() {
        UsersSynchronization user = synchronization();
        when(repository.findById(DNI)).thenReturn(Optional.of(user));

        assertThat(service.findById(DNI)).isSameAs(user);
    }

    @Test
    void findByIdReturnsNullWhenMissing() {
        when(repository.findById(DNI)).thenReturn(Optional.empty());

        assertThat(service.findById(DNI)).isNull();
    }

    @Test
    void findAllReturnsEveryUser() {
        List<UsersSynchronization> all = Collections.singletonList(synchronization());
        when(repository.findAll()).thenReturn(all);

        assertThat(service.findAll()).isSameAs(all);
    }

    @Test
    void findAllByParameterLooksUpUsersByTheGivenIds() {
        List<String> ids = Arrays.asList(DNI, OTHER_DNI);
        List<UsersSynchronization> found = Collections.singletonList(synchronization());
        when(repository.findAllById(ids)).thenReturn(found);

        assertThat(service.findAllByParameter(ids)).isSameAs(found);
    }

    @Test
    void findAllMapCurrentlyReturnsNull() {
        // documents bug #15
        assertThat(service.findAllMap()).isNull();
    }
}
