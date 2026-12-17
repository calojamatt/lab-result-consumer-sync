package com.dyts.lrcs.it;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDB;
import com.amazonaws.services.dynamodbv2.AmazonDynamoDBClientBuilder;
import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.amazonaws.services.dynamodbv2.model.BillingMode;
import com.amazonaws.services.dynamodbv2.model.CreateTableRequest;
import com.amazonaws.services.sqs.AmazonSQS;
import com.amazonaws.services.sqs.AmazonSQSClientBuilder;
import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.localstack.LocalStackContainer;
import org.testcontainers.utility.DockerImageName;

import static com.dyts.lrcs.fixtures.UserFixtures.SOURCE;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.DYNAMODB;
import static org.testcontainers.containers.localstack.LocalStackContainer.Service.SQS;

/**
 * Base class for integration tests: starts the whole application against a real PostgreSQL and LocalStack
 * (SQS and DynamoDB). The containers start once and are shared by every integration test class.
 */
@SpringBootTest
@ActiveProfiles(AbstractIntegrationTest.TEST_PROFILE)
public abstract class AbstractIntegrationTest {

    static final String TEST_PROFILE = "test";

    /** Queue the SQS listener reads ({@code lab-result.user-sync.topic.name}). */
    protected static final String USER_SYNC_QUEUE = "LAB_RESULT_USER_SYNC";

    private static final DockerImageName POSTGRES_IMAGE = DockerImageName.parse("postgres:16-alpine");
    // newer LocalStack releases may need an auth token; this one runs without an account
    private static final DockerImageName LOCALSTACK_IMAGE = DockerImageName.parse("localstack/localstack:4.0.3");
    private static final String SCHEMA_INIT_SCRIPT = "db/init-schemas.sql";

    protected static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(POSTGRES_IMAGE).withInitScript(SCHEMA_INIT_SCRIPT);

    // queue URLs follow the host and port of each request, so they use the port Testcontainers mapped
    private static final String SQS_ENDPOINT_STRATEGY = "SQS_ENDPOINT_STRATEGY";
    private static final String DYNAMIC_STRATEGY = "dynamic";

    protected static final LocalStackContainer LOCALSTACK =
            new LocalStackContainer(LOCALSTACK_IMAGE)
                    .withServices(SQS, DYNAMODB)
                    .withEnv(SQS_ENDPOINT_STRATEGY, DYNAMIC_STRATEGY);

    static {
        // started once per JVM; Testcontainers stops them when the test run ends
        POSTGRES.start();
        LOCALSTACK.start();
        createUserSyncQueue();
        createUsersTable();
    }

    @DynamicPropertySource
    static void containerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);

        registry.add("cloud.aws.region.static", LOCALSTACK::getRegion);
        registry.add("cloud.aws.credentials.access-key", LOCALSTACK::getAccessKey);
        registry.add("cloud.aws.credentials.secret-key", LOCALSTACK::getSecretKey);
        registry.add("cloud.aws.sqs.endpoint", () -> LOCALSTACK.getEndpointOverride(SQS).toString());
        registry.add("cloud.aws.dynamodb.endpoint", () -> LOCALSTACK.getEndpointOverride(DYNAMODB).toString());

        registry.add("lab-result.user-sync.topic.name", () -> USER_SYNC_QUEUE);
        registry.add("lab-result.sync.source", () -> SOURCE);
    }

    /** SQS client for the tests themselves (sending and inspecting messages). */
    protected static AmazonSQS sqsClient() {
        return AmazonSQSClientBuilder.standard()
                .withEndpointConfiguration(endpoint(SQS))
                .withCredentials(credentials())
                .build();
    }

    /** DynamoDB client for the tests themselves (creating the table, reading items). */
    protected static AmazonDynamoDB dynamoDbClient() {
        return AmazonDynamoDBClientBuilder.standard()
                .withEndpointConfiguration(endpoint(DYNAMODB))
                .withCredentials(credentials())
                .build();
    }

    private static void createUserSyncQueue() {
        sqsClient().createQueue(USER_SYNC_QUEUE);
    }

    private static void createUsersTable() {
        // table name and key schema come from the @DynamoDBTable model, so they can't drift
        CreateTableRequest request = new DynamoDBMapper(dynamoDbClient())
                .generateCreateTableRequest(UsersSynchronizationItem.class)
                .withBillingMode(BillingMode.PAY_PER_REQUEST);
        dynamoDbClient().createTable(request);
    }

    private static AwsClientBuilder.EndpointConfiguration endpoint(LocalStackContainer.Service service) {
        return new AwsClientBuilder.EndpointConfiguration(
                LOCALSTACK.getEndpointOverride(service).toString(), LOCALSTACK.getRegion());
    }

    private static AWSStaticCredentialsProvider credentials() {
        return new AWSStaticCredentialsProvider(
                new BasicAWSCredentials(LOCALSTACK.getAccessKey(), LOCALSTACK.getSecretKey()));
    }
}
