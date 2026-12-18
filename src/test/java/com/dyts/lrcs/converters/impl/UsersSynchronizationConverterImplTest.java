package com.dyts.lrcs.converters.impl;

import com.dyts.lrcs.infrastructure.database.postgres.entity.Users;
import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersSynchronization;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.DOCUMENT_TYPE;
import static com.dyts.lrcs.fixtures.UserFixtures.EMAIL;
import static com.dyts.lrcs.fixtures.UserFixtures.FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.LAST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

class UsersSynchronizationConverterImplTest {

    private final UsersSynchronizationConverterImpl converter = new UsersSynchronizationConverterImpl();

    @Test
    void convertMapsUserFieldsAndLeavesStateUnset() {
        UsersSynchronization result = converter.convert(users());

        // state is set later, by UsersSynchronizationServiceImpl.saveAll
        assertThat(result).isEqualTo(UsersSynchronization.builder()
                .withDni(DNI)
                .withDocumentType(DOCUMENT_TYPE)
                .withFirstName(FIRST_NAME)
                .withLastName(LAST_NAME)
                .withEmail(EMAIL)
                .build());
    }

    @Test
    void convertListKeepsOrder() {
        List<UsersSynchronization> result =
                converter.convert(Arrays.asList(users(DNI, FIRST_NAME), users(OTHER_DNI, OTHER_FIRST_NAME)));

        assertThat(result)
                .extracting(UsersSynchronization::getDni, UsersSynchronization::getFirstName)
                .containsExactly(tuple(DNI, FIRST_NAME), tuple(OTHER_DNI, OTHER_FIRST_NAME));
    }

    @Test
    void convertEmptyListReturnsEmptyList() {
        assertThat(converter.convert(Collections.<Users>emptyList())).isEmpty();
    }
}
