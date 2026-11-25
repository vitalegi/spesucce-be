package it.vitalegi.spesucce.csv;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CsvParserTest {

    @Test
    void given_simpleRows_when_parse_then_fieldsAreSplitBySeparator() {
        // given
        String text = "a;b;c\r\n1;2;3\n";

        // when
        List<CsvParser.Row> rows = CsvParser.parse(text, ';');

        // then
        assertThat(rows).extracting(CsvParser.Row::fields)
                .containsExactly(List.of("a", "b", "c"), List.of("1", "2", "3"));
        assertThat(rows).extracting(CsvParser.Row::line).containsExactly(1, 2);
    }

    @Test
    void given_quotedFields_when_parse_then_separatorsQuotesAndNewlinesAreKept() {
        // given
        String text = "\"x;y\";\"he said \"\"hi\"\"\";\"two\nlines\"\nnext;row;end";

        // when
        List<CsvParser.Row> rows = CsvParser.parse(text, ';');

        // then
        assertThat(rows.getFirst().fields()).containsExactly("x;y", "he said \"hi\"", "two\nlines");
        assertThat(rows.get(1).line()).isEqualTo(3);
    }

    @Test
    void given_blankLines_when_parse_then_theyAreSkipped() {
        // given
        String text = "a\tb\n\n   \nc\td\n";

        // when
        List<CsvParser.Row> rows = CsvParser.parse(text, '\t');

        // then
        assertThat(rows).extracting(CsvParser.Row::line).containsExactly(1, 4);
    }

    @Test
    void given_unterminatedQuote_when_parse_then_throws() {
        // given
        String text = "\"abc;def\n";

        // when / then
        assertThatThrownBy(() -> CsvParser.parse(text, ';')).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void given_valuesWithSpecialCharacters_when_format_then_theyAreQuoted() {
        // given
        List<String> fields = List.of("plain", "with;sep", "with \"quote\"", "");

        // when
        String line = CsvParser.format(fields, ';');

        // then
        assertThat(line).isEqualTo("plain;\"with;sep\";\"with \"\"quote\"\"\";");
    }
}
