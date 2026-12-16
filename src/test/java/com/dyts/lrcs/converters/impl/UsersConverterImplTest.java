package com.dyts.lrcs.converters.impl;

import com.dyts.lrcs.dtos.UserSynchronizationDto;
import com.dyts.lrcs.infrastructure.database.postgres.entity.Users;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Arrays;
import java.util.Collections;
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
import static com.dyts.lrcs.fixtures.UserFixtures.dto;
import static com.dyts.lrcs.fixtures.UserFixtures.encoded;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UsersConverterImplTest {

    private static final String SAMPLE_RAW_PASSWORD = "45758012";

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsersConverterImpl converter;

    @Test
    void convertMapsEveryFieldAndAppliesDefaults() {
        when(passwordEncoder.encode(DNI)).thenReturn(encoded(DNI));

        Users result = converter.convert(dto());

        assertThat(result).isEqualTo(Users.builder()
                .withDni(DNI)
                .withUsername(DNI)
                .withPassword(encoded(DNI))
                .withDocumentType(DOCUMENT_TYPE)
                .withName(FIRST_NAME)
                .withLastName(LAST_NAME)
                .withEmail(EMAIL)
                .withState(ACTIVE_STATE)
                .withRol(USER_ROLE)
                .withSource(SOURCE)
                .build());
    }

    @Test
    void convertListKeepsOrderAndEncodesEachDni() {
        when(passwordEncoder.encode(DNI)).thenReturn(encoded(DNI));
        when(passwordEncoder.encode(OTHER_DNI)).thenReturn(encoded(OTHER_DNI));

        List<Users> result = converter.convert(Arrays.asList(dto(DNI, FIRST_NAME), dto(OTHER_DNI, OTHER_FIRST_NAME)));

        assertThat(result)
                .extracting(Users::getUsername, Users::getName, Users::getPassword)
                .containsExactly(
                        tuple(DNI, FIRST_NAME, encoded(DNI)),
                        tuple(OTHER_DNI, OTHER_FIRST_NAME, encoded(OTHER_DNI)));
    }

    @Test
    void convertEmptyListReturnsEmptyListWithoutEncoding() {
        List<Users> result = converter.convert(Collections.<UserSynchronizationDto>emptyList());

        assertThat(result).isEmpty();
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void realEncoderProducesHashThatMatchesOnlyTheOriginalDni() {
        PasswordEncoder realEncoder = new BCryptPasswordEncoder();
        UsersConverterImpl realConverter = new UsersConverterImpl(realEncoder);

        String hash = realConverter.convert(dto()).getPassword();
        String realPassword = realEncoder.encode(SAMPLE_RAW_PASSWORD);

        // BCrypt is one-way: there is no decode, the hash is verified with matches()
        assertThat(hash).isNotEqualTo(DNI);
        assertThat(realEncoder.matches(DNI, hash)).isTrue();
        assertThat(realEncoder.matches(OTHER_DNI, hash)).isFalse();
    }
}
