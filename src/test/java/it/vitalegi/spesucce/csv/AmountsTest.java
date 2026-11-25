package it.vitalegi.spesucce.csv;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AmountsTest {

    @Test
    void given_italianFormatWithCurrency_when_parse_then_amountIsRead() {
        // given
        String value = "1.250,15 € ";

        // when / then
        assertThat(Amounts.parse(value)).isEqualByComparingTo("1250.15");
    }

    @Test
    void given_plainDecimal_when_parse_then_amountIsRead() {
        // given
        String value = "-50.15";

        // when / then
        assertThat(Amounts.parse(value)).isEqualByComparingTo("-50.15");
    }

    @Test
    void given_moreThanSixDecimals_when_parse_then_throws() {
        // given
        String value = "1.1234567";

        // when / then
        assertThatThrownBy(() -> Amounts.parse(value)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void given_text_when_parse_then_throws() {
        // given
        String value = "abc";

        // when / then
        assertThatThrownBy(() -> Amounts.parse(value)).isInstanceOf(IllegalArgumentException.class);
    }
}
