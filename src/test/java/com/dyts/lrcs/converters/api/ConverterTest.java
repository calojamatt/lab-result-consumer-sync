package com.dyts.lrcs.converters.api;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class ConverterTest {

    private static final String PREFIX = "converted-";
    private static final String FIRST = "first";
    private static final String SECOND = "second";

    // only the single-item method is implemented, so convert(List) uses the interface default
    private final Converter<String, String> converter = value -> PREFIX + value;

    @Test
    void defaultListConvertAppliesConvertToEachItemInOrder() {
        assertThat(converter.convert(Arrays.asList(FIRST, SECOND))).containsExactly(PREFIX + FIRST, PREFIX + SECOND);
    }

    @Test
    void defaultListConvertOfEmptyListIsEmpty() {
        assertThat(converter.convert(Collections.<String>emptyList())).isEmpty();
    }
}
