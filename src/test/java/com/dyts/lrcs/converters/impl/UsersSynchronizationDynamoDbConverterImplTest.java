package com.dyts.lrcs.converters.impl;

import com.dyts.lrcs.infrastructure.database.dynamodb.datamodel.UsersSynchronizationItem;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.List;

import static com.dyts.lrcs.fixtures.UserFixtures.ACTIVE_STATE;
import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.DOCUMENT_TYPE;
import static com.dyts.lrcs.fixtures.UserFixtures.EMAIL;
import static com.dyts.lrcs.fixtures.UserFixtures.FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.LAST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.SOURCE;
import static com.dyts.lrcs.fixtures.UserFixtures.USER_ROLE;
import static com.dyts.lrcs.fixtures.UserFixtures.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class UsersSynchronizationDynamoDbConverterImplTest {

    private static final String PASSWORD_FIELD = "password";

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private final UsersSynchronizationDynamoDbConverterImpl converter =
            new UsersSynchronizationDynamoDbConverterImpl(passwordEncoder);

    @Test
    void convertMapsFieldsAndAppliesDefaults() {
        UsersSynchronizationItem result = converter.convert(users());

        // the partition key (user) is only set by the repository on save
        assertThat(result)
                .usingRecursiveComparison()
                .ignoringFields(PASSWORD_FIELD)
                .isEqualTo(UsersSynchronizationItem.builder()
                        .withUsername(DNI)
                        .withDni(DNI)
                        .withDocumentType(DOCUMENT_TYPE)
                        .withFirstName(FIRST_NAME)
                        .withLastName(LAST_NAME)
                        .withEmail(EMAIL)
                        .withState(ACTIVE_STATE)
                        .withRol(USER_ROLE)
                        .withSource(SOURCE)
                        .build());
    }

    @Test
    void convertStoresBcryptHashOfTheDni() {
        String hash = converter.convert(users()).getPassword();

        assertThat(hash).isNotEqualTo(DNI);
        assertThat(passwordEncoder.matches(DNI, hash)).isTrue();
        assertThat(passwordEncoder.matches(OTHER_DNI, hash)).isFalse();
    }

    @Test
    void convertListKeepsOrder() {
        List<UsersSynchronizationItem> result =
                converter.convert(Arrays.asList(users(DNI, FIRST_NAME), users(OTHER_DNI, OTHER_FIRST_NAME)));

        assertThat(result)
                .extracting(UsersSynchronizationItem::getDni, UsersSynchronizationItem::getFirstName)
                .containsExactly(tuple(DNI, FIRST_NAME), tuple(OTHER_DNI, OTHER_FIRST_NAME));
    }
}
