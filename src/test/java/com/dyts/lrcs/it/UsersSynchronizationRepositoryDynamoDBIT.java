package com.dyts.lrcs.it;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import com.dyts.lrcs.infrastructure.database.dynamodb.repository.UsersSynchronizationRepositoryDynamoDB;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.PARTITION_KEY;
import static com.dyts.lrcs.fixtures.UserFixtures.dynamoUser;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * The DynamoDB repository against a real DynamoDB (LocalStack).
 */
class UsersSynchronizationRepositoryDynamoDBIT extends AbstractIntegrationTest {

    @Autowired
    private UsersSynchronizationRepositoryDynamoDB repository;

    @Autowired
    private DynamoDBMapper dynamoDBMapper;

    @AfterEach
    void deleteItem() {
        dynamoDBMapper.delete(UsersSynchronizationItem.builder().withUser(PARTITION_KEY).build());
    }

    @Test
    void saveStoresTheItemUnderDocumentTypeAndDni() {
        UsersSynchronizationItem user = dynamoUser();

        repository.save(user);

        UsersSynchronizationItem stored = dynamoDBMapper.load(UsersSynchronizationItem.class, PARTITION_KEY);
        assertThat(stored).isEqualTo(user);
    }

    @Test
    void findUserByDniDoesNotFindSavedItems() {
        // documents bug #12: the lookup uses the DNI alone, but items are keyed by document type + DNI
        repository.save(dynamoUser());

        assertThat(repository.findUserByDni(DNI)).isNull();
    }
}
