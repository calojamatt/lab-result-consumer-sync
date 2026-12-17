package com.dyts.lrcs.it;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.model.QueueAttributeName;
import com.dyts.lrcs.dtos.UserSynchronizationDto;
import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersSynchronization;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserOldSchemaRepository;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserRepository;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserSynchronizationRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.util.Arrays;
import java.util.Map;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_SOURCE;
import static com.dyts.lrcs.fixtures.UserFixtures.PARTITION_KEY;
import static com.dyts.lrcs.fixtures.UserFixtures.SYNCHRONIZED_STATE;
import static com.dyts.lrcs.fixtures.UserFixtures.dto;
import static com.dyts.lrcs.fixtures.UserFixtures.json;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * End to end: a message sent to the SQS queue is consumed by the listener and the user ends up in Postgres
 * and DynamoDB.
 */
class UserSynchronizationSqsFlowIT extends AbstractIntegrationTest {

    /** Upper bound for the listener to pick up and process a message; it usually takes about a second. */
    private static final Duration PROCESSING_TIMEOUT = Duration.ofSeconds(30);
    private static final long ONE_ROW = 1L;
    private static final int EMPTY_QUEUE = 0;

    private static final AmazonSQS SQS = sqsClient();

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserOldSchemaRepository userOldSchemaRepository;

    @Autowired
    private UserSynchronizationRepository userSynchronizationRepository;

    @Autowired
    private DynamoDBMapper dynamoDBMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private String queueUrl;

    @BeforeEach
    void setUp() {
        queueUrl = SQS.getQueueUrl(USER_SYNC_QUEUE).getQueueUrl();
        cleanStores();
    }

    @AfterEach
    void tearDown() {
        cleanStores();
    }

    @Test
    void messageFromThisLocationSynchronizesTheUserEverywhere() {
        send(dto());

        await().atMost(PROCESSING_TIMEOUT).untilAsserted(() -> {
            assertThat(userRepository.findById(DNI)).isPresent();
            assertThat(userOldSchemaRepository.findById(DNI)).isPresent();
            assertThat(userSynchronizationRepository.findById(DNI))
                    .map(UsersSynchronization::getState)
                    .contains(SYNCHRONIZED_STATE);
            assertThat(dynamoDBMapper.load(UsersSynchronizationItem.class, PARTITION_KEY)).isNotNull();
        });

        UsersSynchronizationItem item = dynamoDBMapper.load(UsersSynchronizationItem.class, PARTITION_KEY);
        assertThat(passwordEncoder.matches(DNI, item.getPassword())).isTrue();
        awaitQueueEmpty();
    }

    @Test
    void messageFromAnotherLocationIsConsumedWithoutStoringAnything() {
        send(dto(DNI, FIRST_NAME, OTHER_SOURCE));

        // once the message is deleted, the listener has finished with it
        awaitQueueEmpty();

        assertThat(userRepository.count()).isZero();
        assertThat(userOldSchemaRepository.count()).isZero();
        assertThat(userSynchronizationRepository.count()).isZero();
        assertThat(dynamoDBMapper.load(UsersSynchronizationItem.class, PARTITION_KEY)).isNull();
    }

    @Test
    void repeatedMessageDoesNotDuplicateTheUser() {
        send(dto());
        await().atMost(PROCESSING_TIMEOUT).until(() -> userRepository.existsById(DNI));
        awaitQueueEmpty();

        send(dto());
        awaitQueueEmpty();

        assertThat(userRepository.count()).isEqualTo(ONE_ROW);
        assertThat(userOldSchemaRepository.count()).isEqualTo(ONE_ROW);
        assertThat(userSynchronizationRepository.count()).isEqualTo(ONE_ROW);
    }

    private void send(UserSynchronizationDto message) {
        SQS.sendMessage(queueUrl, json(message));
    }

    private void awaitQueueEmpty() {
        await().atMost(PROCESSING_TIMEOUT).until(() -> messagesInQueue() == EMPTY_QUEUE);
    }

    /** Messages waiting plus messages being processed (received but not deleted yet). */
    private int messagesInQueue() {
        Map<String, String> attributes = SQS.getQueueAttributes(queueUrl, Arrays.asList(
                QueueAttributeName.ApproximateNumberOfMessages.toString(),
                QueueAttributeName.ApproximateNumberOfMessagesNotVisible.toString())).getAttributes();
        return attributes.values().stream().mapToInt(Integer::parseInt).sum();
    }

    private void cleanStores() {
        userRepository.deleteAll();
        userOldSchemaRepository.deleteAll();
        userSynchronizationRepository.deleteAll();
        dynamoDBMapper.delete(UsersSynchronizationItem.builder().withUser(PARTITION_KEY).build());
    }
}
