package com.escapehub.game.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class AnswerNormalizerTests {

	@ParameterizedTest
	@ValueSource(strings = { "Cologny", "cologny", "COLOGNY", "  cologny ", "Cológny", "\tCOLÓGNY\n" })
	void sameAnswerWrittenDifferentlyIsNormalizedTheSame(String answer) {
		assertThat(AnswerNormalizer.normalize(answer)).isEqualTo("cologny");
	}

	@Test
	void greekAccentsDiaeresisAndFinalSigmaAreIgnored() {
		assertThat(AnswerNormalizer.normalize("ΦΡΑΝΚΕΝΣΤΑΪΝ")).isEqualTo("φρανκενσταιν");
		assertThat(AnswerNormalizer.normalize("Φρανκενστάιν")).isEqualTo("φρανκενσταιν");
		assertThat(AnswerNormalizer.normalize("Κολονί")).isEqualTo("κολονι");
		assertThat(AnswerNormalizer.normalize("ΜΑΡΙΟΣ")).isEqualTo(AnswerNormalizer.normalize("Μάριος"));
	}

	@Test
	void spacesInsideAreCollapsedToOne() {
		assertThat(AnswerNormalizer.normalize("  Mary   Shelley  ")).isEqualTo("mary shelley");
	}

	@ParameterizedTest
	@NullAndEmptySource
	@ValueSource(strings = { "   ", "\t\n" })
	void missingAnswerIsEmpty(String answer) {
		assertThat(AnswerNormalizer.normalize(answer)).isEmpty();
	}

	@Test
	void matchesAnyAcceptedAnswer() {
		List<String> accepted = List.of("Cologny", "Κολονί");

		assertThat(AnswerNormalizer.matchesAny(" cologny", accepted)).isTrue();
		assertThat(AnswerNormalizer.matchesAny("ΚΟΛΟΝΙ", accepted)).isTrue();
		assertThat(AnswerNormalizer.matchesAny("Geneva", accepted)).isFalse();
		assertThat(AnswerNormalizer.matchesAny("Colognyy", accepted)).isFalse();
	}

	@Test
	void emptyAnswerNeverMatches() {
		assertThat(AnswerNormalizer.matchesAny("  ", List.of("Cologny"))).isFalse();
		assertThat(AnswerNormalizer.matchesAny(null, List.of("Cologny"))).isFalse();
		assertThat(AnswerNormalizer.matchesAny("Cologny", List.of())).isFalse();
	}

}
