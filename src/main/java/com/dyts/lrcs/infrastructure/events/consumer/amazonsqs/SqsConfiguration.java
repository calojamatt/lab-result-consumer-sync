/*
 * Development and Technologies Solutions S.A.S - D&TS
 * www.dytssol.com
 *
 * Copyright © 2015 - 2022
 * All right reserved.
 *
 * lab-result-consumer-sync
 * SqsConfiguration
 */
package com.dyts.lrcs.infrastructure.events.consumer.amazonsqs;

import com.amazonaws.auth.AWSStaticCredentialsProvider;
import com.amazonaws.auth.BasicAWSCredentials;
import com.amazonaws.client.builder.AwsClientBuilder;
import com.amazonaws.services.sqs.AmazonSQSAsync;
import com.amazonaws.services.sqs.AmazonSQSAsyncClientBuilder;
import com.amazonaws.services.sqs.buffered.AmazonSQSBufferedAsyncClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.aws.messaging.core.QueueMessagingTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Amazon SQS client used by the {@code @SqsListener} container and the {@link QueueMessagingTemplate}.
 * <p>
 * Defining the client here replaces the one Spring Cloud AWS would create, so the endpoint can be overridden
 * (for example, to LocalStack in integration tests) through {@code cloud.aws.sqs.endpoint}. When that property
 * is blank, the client connects to AWS in the configured region.
 *
 * @author <a href:"carlos.maturana@dytssol.com">Carlos Maturana</a>
 * @version 1.1.0
 * @created 5/05/22 20
 * @since 1.0.0
 */
@Configuration
public class SqsConfiguration {

    static final String SQS_CLIENT_BEAN_NAME = "amazonSQS";

    @Value("${cloud.aws.region.static}")
    private String region;

    @Value("${cloud.aws.credentials.access-key}")
    private String accessKey;

    @Value("${cloud.aws.credentials.secret-key}")
    private String secretKey;

    @Value("${cloud.aws.sqs.endpoint:}")
    private String endpoint;

    /**
     * Named {@value #SQS_CLIENT_BEAN_NAME}: Spring Cloud AWS only skips creating its own client when a bean
     * with that name exists.
     */
    @Bean(name = SQS_CLIENT_BEAN_NAME, destroyMethod = "shutdown")
    public AmazonSQSAsync amazonSQS() {

        final AmazonSQSAsyncClientBuilder builder = AmazonSQSAsyncClientBuilder.standard()
                .withCredentials(new AWSStaticCredentialsProvider(new BasicAWSCredentials(accessKey, secretKey)));

        if (StringUtils.hasText(endpoint)) {
            builder.withEndpointConfiguration(new AwsClientBuilder.EndpointConfiguration(endpoint, region));
        } else {
            builder.withRegion(region);
        }

        // same buffered client Spring Cloud AWS creates by default
        return new AmazonSQSBufferedAsyncClient(builder.build());
    }

    @Bean
    public QueueMessagingTemplate queueMessagingTemplate(AmazonSQSAsync amazonSQSAsync) {

        return new QueueMessagingTemplate(amazonSQSAsync);
    }
}
