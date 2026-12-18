package com.dyts.lrcs.it;

import com.amazonaws.services.dynamodbv2.datamodeling.DynamoDBMapper;
import com.amazonaws.services.sqs.AmazonSQSAsync;
import com.amazonaws.services.sqs.buffered.AmazonSQSBufferedAsyncClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.aws.messaging.listener.SimpleMessageListenerContainer;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The application starts against the test containers, with the SQS listener running.
 */
class ApplicationContextIT extends AbstractIntegrationTest {

    @Autowired
    private SimpleMessageListenerContainer sqsListenerContainer;

    @Autowired
    private AmazonSQSAsync amazonSQSAsync;

    @Autowired
    private DynamoDBMapper dynamoDBMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void sqsListenerIsRunning() {
        assertThat(sqsListenerContainer.isRunning()).isTrue();
    }

    @Test
    void sqsClientIsTheApplicationsBufferedClient() {
        // the app's SqsConfiguration replaces the client Spring Cloud AWS would create
        assertThat(amazonSQSAsync).isInstanceOf(AmazonSQSBufferedAsyncClient.class);
    }

    @Test
    void dynamoDbMapperAndPasswordEncoderAreConfigured() {
        assertThat(dynamoDBMapper).isNotNull();
        assertThat(passwordEncoder).isInstanceOf(BCryptPasswordEncoder.class);
    }
}
