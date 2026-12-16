package com.dyts.lrcs.converters.impl;

import com.dyts.lrcs.dtos.UserSynchronizationDto;
import com.google.gson.JsonSyntaxException;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.OTHER_FIRST_NAME;
import static com.dyts.lrcs.fixtures.UserFixtures.dto;
import static com.dyts.lrcs.fixtures.UserFixtures.json;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonConverterImplTest {

    /** JSON cut off in the middle of a value. */
    private static final String MALFORMED_JSON = "{\"dni\":";

    @Test
    void fromJsonReadsEveryField() {
        UserSynchronizationDto expected = dto();

        assertThat(JsonConverterImpl.fromJson(json(expected), UserSynchronizationDto.class)).isEqualTo(expected);
    }

    @Test
    void fromJsonListReadsEachElementInOrder() {
        List<String> messages = Arrays.asList(json(dto(DNI, FIRST_NAME)), json(dto(OTHER_DNI, OTHER_FIRST_NAME)));

        List<UserSynchronizationDto> result = JsonConverterImpl.fromJson(messages, UserSynchronizationDto.class);

        assertThat(result).extracting(UserSynchronizationDto::getDni).containsExactly(DNI, OTHER_DNI);
    }

    @Test
    void toJsonRoundTripsThroughFromJson() {
        UserSynchronizationDto original = dto();

        String json = JsonConverterImpl.toJson(original);

        assertThat(JsonConverterImpl.fromJson(json, UserSynchronizationDto.class)).isEqualTo(original);
    }

    @Test
    void fromJsonRejectsMalformedJson() {
        assertThatThrownBy(() -> JsonConverterImpl.fromJson(MALFORMED_JSON, UserSynchronizationDto.class))
                .isInstanceOf(JsonSyntaxException.class);
    }
}
