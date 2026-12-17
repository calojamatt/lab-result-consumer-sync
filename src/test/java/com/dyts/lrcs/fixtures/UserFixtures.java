package com.dyts.lrcs.fixtures;

import com.dyts.lrcs.dtos.UserSynchronizationDto;
import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import com.dyts.lrcs.infrastructure.database.postgres.entity.Users;
import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersSynchronization;

/**
 * Shared test data for the user synchronization flow.
 */
public final class UserFixtures {

    public static final String DNI = "1001234567";
    public static final String OTHER_DNI = "1009876543";
    public static final String DOCUMENT_TYPE = "CC";
    public static final String FIRST_NAME = "Ana";
    public static final String OTHER_FIRST_NAME = "Luis";
    public static final String LAST_NAME = "Perez";
    public static final String EMAIL = "ana.perez@example.com";
    public static final String SOURCE = "LAB";
    public static final String OTHER_SOURCE = "OTHER_LAB";

    /** Values the application assigns to every synchronized user. */
    public static final String ACTIVE_STATE = "A";
    public static final String USER_ROLE = "USUARIO";
    public static final String SYNCHRONIZED_STATE = "SYNCHRONIZED";

    /** Password already stored on a {@link Users} entity (its content doesn't matter). */
    public static final String STORED_PASSWORD_HASH = "stored-password-hash";

    /** DynamoDB partition key of the user built by {@link #dynamoUser()}: document type followed by DNI. */
    public static final String PARTITION_KEY = DOCUMENT_TYPE + DNI;

    private static final String ENCODED_PREFIX = "encoded-";

    private UserFixtures() {
    }

    /** What a stubbed password encoder returns for {@code rawPassword}. */
    public static String encoded(String rawPassword) {
        return ENCODED_PREFIX + rawPassword;
    }

    public static UserSynchronizationDto dto() {
        return dto(DNI, FIRST_NAME);
    }

    public static UserSynchronizationDto dto(String dni, String firstName) {
        return dto(dni, firstName, SOURCE);
    }

    public static UserSynchronizationDto dto(String dni, String firstName, String source) {
        return UserSynchronizationDto.builder()
                .withDni(dni)
                .withDniType(DOCUMENT_TYPE)
                .withFirstName(firstName)
                .withLastName(LAST_NAME)
                .withEmail(EMAIL)
                .withSource(source)
                .build();
    }

    public static Users users() {
        return users(DNI, FIRST_NAME);
    }

    public static Users users(String dni, String name) {
        return Users.builder()
                .withDni(dni)
                .withUsername(dni)
                .withPassword(STORED_PASSWORD_HASH)
                .withDocumentType(DOCUMENT_TYPE)
                .withName(name)
                .withLastName(LAST_NAME)
                .withEmail(EMAIL)
                .withState(ACTIVE_STATE)
                .withRol(USER_ROLE)
                .withSource(SOURCE)
                .build();
    }

    /** JSON message as the producers send it, built from the given DTO's fields. */
    public static String json(UserSynchronizationDto dto) {
        return String.format("{\"dni\":\"%s\",\"dniType\":\"%s\",\"firstName\":\"%s\",\"lastName\":\"%s\","
                        + "\"email\":\"%s\",\"source\":\"%s\"}",
                dto.getDni(), dto.getDniType(), dto.getFirstName(), dto.getLastName(),
                dto.getEmail(), dto.getSource());
    }

    /** Postgres {@code user_synchronization} row before the service sets its state. */
    public static UsersSynchronization synchronization() {
        return synchronization(DNI);
    }

    public static UsersSynchronization synchronization(String dni) {
        return UsersSynchronization.builder()
                .withDni(dni)
                .withDocumentType(DOCUMENT_TYPE)
                .withFirstName(FIRST_NAME)
                .withLastName(LAST_NAME)
                .withEmail(EMAIL)
                .build();
    }

    /** DynamoDB item as the converter builds it: the partition key is still unset. */
    public static UsersSynchronizationItem dynamoUser() {
        return dynamoUser(DNI, DOCUMENT_TYPE);
    }

    public static UsersSynchronizationItem dynamoUser(
            String dni, String documentType) {
        return UsersSynchronizationItem.builder()
                .withUsername(dni)
                .withPassword(STORED_PASSWORD_HASH)
                .withDni(dni)
                .withDocumentType(documentType)
                .withFirstName(FIRST_NAME)
                .withLastName(LAST_NAME)
                .withEmail(EMAIL)
                .withState(ACTIVE_STATE)
                .withRol(USER_ROLE)
                .withSource(SOURCE)
                .build();
    }
}
