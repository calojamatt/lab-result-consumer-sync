package com.dyts.lrcs.managers.impl;

import com.dyts.lrcs.converters.api.Converter;
import com.dyts.lrcs.dtos.UserSynchronizationDto;
import com.dyts.lrcs.infrastructure.database.dynamodb.services.api.UserSynchronizationServiceDynamoDB;
import com.dyts.lrcs.infrastructure.database.postgres.entity.Users;
import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersSynchronization;
import com.dyts.lrcs.infrastructure.database.postgres.services.api.UserService;
import com.dyts.lrcs.infrastructure.database.postgres.services.api.UserSynchronizationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.DOCUMENT_TYPE;
import static com.dyts.lrcs.fixtures.UserFixtures.FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.dto;
import static com.dyts.lrcs.fixtures.UserFixtures.dynamoUser;
import static com.dyts.lrcs.fixtures.UserFixtures.synchronization;
import static com.dyts.lrcs.fixtures.UserFixtures.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserSynchronizationManagerImplTest {

    private static final String STORE_FAILURE = "DynamoDB unavailable";
    private static final Users NOT_FOUND = null;

    @Mock
    private UserService userService;

    @Mock
    private UserSynchronizationService userSynchronizationService;

    @Mock
    private UserSynchronizationServiceDynamoDB userSynchronizationServiceDynamoDB;

    @Mock
    private Converter<Users, UserSynchronizationDto> dtoToUsersConverter;

    @Mock
    private Converter<UsersSynchronization, Users> usersToSynchronizationConverter;

    @Mock
    private Converter<com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronization, Users>
            usersToDynamoConverter;

    private UserSynchronizationManagerImpl manager;

    private final List<UserSynchronizationDto> dtos =
            Arrays.asList(dto(DNI, FIRST_NAME), dto(OTHER_DNI, OTHER_FIRST_NAME));
    private final Users newUser = users(DNI, FIRST_NAME);
    private final Users otherUser = users(OTHER_DNI, OTHER_FIRST_NAME);

    @BeforeEach
    void setUp() {
        // three Converter mocks differ only by generic type, so @InjectMocks can't tell them apart
        manager = new UserSynchronizationManagerImpl(userService, userSynchronizationService,
                userSynchronizationServiceDynamoDB, dtoToUsersConverter, usersToSynchronizationConverter,
                usersToDynamoConverter);
    }

    @Test
    void newUsersAreSavedToEveryStore() {
        List<Users> converted = Arrays.asList(newUser, otherUser);
        List<UsersSynchronization> synchronizations = Arrays.asList(synchronization(DNI), synchronization(OTHER_DNI));
        List<com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronization> dynamoItems =
                Arrays.asList(dynamoUser(DNI, DOCUMENT_TYPE), dynamoUser(OTHER_DNI, DOCUMENT_TYPE));
        when(dtoToUsersConverter.convert(dtos)).thenReturn(converted);
        when(usersToDynamoConverter.convert(converted)).thenReturn(dynamoItems);
        when(usersToSynchronizationConverter.convert(converted)).thenReturn(synchronizations);

        List<Users> result = manager.usersToSynchronize(dtos);

        assertThat(result).containsExactly(newUser, otherUser);
        verify(userService).saveAll(converted);
        verify(userSynchronizationServiceDynamoDB).saveAll(dynamoItems);
        verify(userSynchronizationService).saveAll(synchronizations);
    }

    @Test
    void existingUsersAreSkipped() {
        List<Users> onlyNewUser = Collections.singletonList(newUser);
        when(dtoToUsersConverter.convert(dtos)).thenReturn(Arrays.asList(newUser, otherUser));
        when(userService.findById(DNI)).thenReturn(NOT_FOUND);
        when(userService.findById(OTHER_DNI)).thenReturn(otherUser);

        List<Users> result = manager.usersToSynchronize(dtos);

        assertThat(result).containsExactly(newUser);
        verify(userService).saveAll(onlyNewUser);
        verify(usersToDynamoConverter).convert(onlyNewUser);
        verify(usersToSynchronizationConverter).convert(onlyNewUser);
    }

    @Test
    void nothingIsSavedWhenEveryUserAlreadyExists() {
        when(dtoToUsersConverter.convert(dtos)).thenReturn(Arrays.asList(newUser, otherUser));
        when(userService.findById(DNI)).thenReturn(newUser);
        when(userService.findById(OTHER_DNI)).thenReturn(otherUser);

        List<Users> result = manager.usersToSynchronize(dtos);

        assertThat(result).isEmpty();
        verify(userService, never()).saveAll(org.mockito.ArgumentMatchers.anyList());
        verifyNoInteractions(userSynchronizationService, userSynchronizationServiceDynamoDB,
                usersToSynchronizationConverter, usersToDynamoConverter);
    }

    @Test
    void storeFailureReturnsEmptyListAndKeepsEarlierWrites() {
        // documents bug #16: Postgres keeps the users even though the sync failed
        List<Users> usersList = Collections.singletonList(newUser);
        List<com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronization> dynamoItems =
                Collections.singletonList(dynamoUser());
        when(usersToDynamoConverter.convert(usersList)).thenReturn(dynamoItems);
        when(userSynchronizationServiceDynamoDB.saveAll(dynamoItems)).thenThrow(new IllegalStateException(STORE_FAILURE));

        List<Users> result = manager.synchronizeUser(usersList);

        assertThat(result).isEmpty();
        verify(userService).saveAll(usersList);
        verifyNoInteractions(userSynchronizationService);
    }
}
