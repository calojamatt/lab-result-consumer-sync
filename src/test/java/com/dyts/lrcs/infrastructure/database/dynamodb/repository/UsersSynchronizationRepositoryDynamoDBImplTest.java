package com.dyts.lrcs.infrastructure.database.dynamodb.repository;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.DOCUMENT_TYPE;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.PARTITION_KEY;
import static com.dyts.lrcs.fixtures.UserFixtures.dynamoUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsersSynchronizationRepositoryDynamoDBImplTest {

    private static final String NO_DOCUMENT_TYPE = null;

    @Mock
    private DynamoDBMapper dynamoDBMapper;

    @InjectMocks
    private UsersSynchronizationRepositoryDynamoDBImpl repository;

    @Test
    void saveSetsThePartitionKeyAndStoresTheItem() {
        UsersSynchronizationItem user = dynamoUser();

        UsersSynchronizationItem result = repository.save(user);

        assertThat(result).isSameAs(user);
        assertThat(result.getUser()).isEqualTo(PARTITION_KEY);
        verify(dynamoDBMapper).save(user);
    }

    @Test
    void saveAllStoresEachItem() {
        UsersSynchronizationItem first = dynamoUser(DNI, DOCUMENT_TYPE);
        UsersSynchronizationItem second = dynamoUser(OTHER_DNI, DOCUMENT_TYPE);
        List<UsersSynchronizationItem> users = Arrays.asList(first, second);

        Iterable<UsersSynchronizationItem> result = repository.saveAll(users);

        assertThat(result).isSameAs(users);
        verify(dynamoDBMapper).save(first);
        verify(dynamoDBMapper).save(second);
    }

    @Test
    void saveWithoutDocumentTypeThrowsBeforeStoring() {
        // documents bug #13
        UsersSynchronizationItem user = dynamoUser(DNI, NO_DOCUMENT_TYPE);

        assertThatThrownBy(() -> repository.save(user)).isInstanceOf(NullPointerException.class);
        verifyNoInteractions(dynamoDBMapper);
    }

    @Test
    void findUserByDniLoadsByTheDniAsPartitionKey() {
        // documents bug #12: items are stored under documentType + dni, so this lookup misses them
        UsersSynchronizationItem user = dynamoUser();
        when(dynamoDBMapper.load(UsersSynchronizationItem.class, DNI)).thenReturn(user);

        assertThat(repository.findUserByDni(DNI)).isSameAs(user);
    }

    @Test
    void unimplementedMethodsReturnEmptyResultsWithoutTouchingDynamoDb() {
        // documents bug #14
        UsersSynchronizationItem user = dynamoUser();
        List<String> ids = Collections.singletonList(DNI);

        assertThat(repository.findById(DNI)).isEmpty();
        assertThat(repository.existsById(DNI)).isFalse();
        assertThat(repository.findAll()).isNull();
        assertThat(repository.findAllById(ids)).isNull();
        assertThat(repository.count()).isZero();
        repository.deleteById(DNI);
        repository.delete(user);
        repository.deleteAll(Collections.singletonList(user));
        repository.deleteAll();

        verifyNoInteractions(dynamoDBMapper);
    }
}
