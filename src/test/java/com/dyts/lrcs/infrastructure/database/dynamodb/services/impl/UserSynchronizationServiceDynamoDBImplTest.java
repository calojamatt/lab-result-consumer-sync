package com.dyts.lrcs.infrastructure.database.dynamodb.services.impl;

import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import com.dyts.lrcs.infrastructure.database.dynamodb.repository.UsersSynchronizationRepositoryDynamoDB;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.DOCUMENT_TYPE;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.dynamoUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserSynchronizationServiceDynamoDBImplTest {

    @Mock
    private UsersSynchronizationRepositoryDynamoDB repository;

    @InjectMocks
    private UserSynchronizationServiceDynamoDBImpl service;

    @Test
    void saveReturnsTheSavedItem() {
        UsersSynchronizationItem user = dynamoUser();
        when(repository.save(user)).thenReturn(user);

        assertThat(service.save(user)).isSameAs(user);
    }

    @Test
    void saveAllReturnsTheSavedItemsAsList() {
        List<UsersSynchronizationItem> users = Arrays.asList(dynamoUser(DNI, DOCUMENT_TYPE), dynamoUser(OTHER_DNI, DOCUMENT_TYPE));
        when(repository.saveAll(users)).thenReturn(users);

        assertThat(service.saveAll(users)).isSameAs(users);
    }

    @Test
    void findByUserDniDelegatesToRepository() {
        UsersSynchronizationItem user = dynamoUser();
        when(repository.findUserByDni(DNI)).thenReturn(user);

        assertThat(service.findByUserDni(DNI)).isSameAs(user);
    }
}
