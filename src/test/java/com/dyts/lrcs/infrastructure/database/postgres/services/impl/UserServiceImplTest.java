package com.dyts.lrcs.infrastructure.database.postgres.services.impl;

import com.dyts.lrcs.infrastructure.database.postgres.entity.Users;
import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersOldSchema;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserOldSchemaRepository;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Timestamp;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {

    private static final String CREATE_TIME_FIELD = "createTime";
    private static final boolean INCLUSIVE = true;

    @Mock
    private UserRepository userRepository;

    @Mock
    private UserOldSchemaRepository userOldSchemaRepository;

    @InjectMocks
    private UserServiceImpl service;

    @Captor
    private ArgumentCaptor<List<UsersOldSchema>> oldSchemaCaptor;

    @Test
    void saveAllWritesLegacyRowsWithEveryFieldMappedAndCreateTime() {
        Users user = users();
        List<Users> usersList = Collections.singletonList(user);
        when(userOldSchemaRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        Timestamp before = new Timestamp(System.currentTimeMillis());

        service.saveAll(usersList);

        Timestamp after = new Timestamp(System.currentTimeMillis());
        verify(userOldSchemaRepository).saveAll(oldSchemaCaptor.capture());
        UsersOldSchema legacy = oldSchemaCaptor.getValue().get(0);
        assertThat(legacy)
                .usingRecursiveComparison()
                .ignoringFields(CREATE_TIME_FIELD)
                .isEqualTo(UsersOldSchema.builder()
                        .withUsername(user.getUsername())
                        .withPassword(user.getPassword())
                        .withDocumentType(user.getDocumentType())
                        .withName(user.getName())
                        .withLastName(user.getLastName())
                        .withEmail(user.getEmail())
                        .withState(user.getState())
                        .withRol(user.getRol())
                        .build());
        assertThat(legacy.getCreateTime()).isBetween(before, after, INCLUSIVE, INCLUSIVE);
    }

    @Test
    void saveAllWritesOneLegacyRowPerUserAndReturnsTheSavedUsers() {
        List<Users> usersList = Arrays.asList(users(DNI, FIRST_NAME), users(OTHER_DNI, OTHER_FIRST_NAME));
        when(userOldSchemaRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));
        when(userRepository.saveAll(usersList)).thenReturn(usersList);

        List<Users> result = service.saveAll(usersList);

        assertThat(result).isSameAs(usersList);
        verify(userOldSchemaRepository).saveAll(oldSchemaCaptor.capture());
        assertThat(oldSchemaCaptor.getValue()).extracting(UsersOldSchema::getUsername).containsExactly(DNI, OTHER_DNI);
    }

    @Test
    void saveFlushesImmediately() {
        Users user = users();

        service.save(user);

        verify(userRepository).saveAndFlush(user);
    }

    @Test
    void updateSavesAndFlushes() {
        Users user = users();

        service.update(user);

        verify(userRepository).saveAndFlush(user);
    }

    @Test
    void deleteDelegatesToRepository() {
        Users user = users();

        service.delete(user);

        verify(userRepository).delete(user);
        verifyNoInteractions(userOldSchemaRepository);
    }

    @Test
    void findByIdReturnsTheUserWhenPresent() {
        Users user = users();
        when(userRepository.findById(DNI)).thenReturn(Optional.of(user));

        assertThat(service.findById(DNI)).isSameAs(user);
    }

    @Test
    void findByIdReturnsNullWhenMissing() {
        when(userRepository.findById(DNI)).thenReturn(Optional.empty());

        assertThat(service.findById(DNI)).isNull();
    }

    @Test
    void findAllReturnsEveryUser() {
        List<Users> all = Collections.singletonList(users());
        when(userRepository.findAll()).thenReturn(all);

        assertThat(service.findAll()).isSameAs(all);
    }

    @Test
    void findAllByParameterLooksUpUsersByTheGivenIds() {
        List<String> ids = Arrays.asList(DNI, OTHER_DNI);
        List<Users> found = Collections.singletonList(users());
        when(userRepository.findAllById(ids)).thenReturn(found);

        assertThat(service.findAllByParameter(ids)).isSameAs(found);
    }

    @Test
    void findAllMapCurrentlyReturnsNull() {
        // documents bug #15
        assertThat(service.findAllMap()).isNull();
    }
}
