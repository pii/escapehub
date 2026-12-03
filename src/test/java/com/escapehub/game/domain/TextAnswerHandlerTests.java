package com.escapehub.game.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.escapehub.mission.domain.Answer;
import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.user.PlayerId;

class TextAnswerHandlerTests {

	private static final PlayerId MARIA = new PlayerId(1);

	private static final Puzzle MEETING = puzzle(List.of("Cologny", "Κολονί"));

	private final TextAnswerHandler handler = new TextAnswerHandler();

	@Test
	void handlesTextAnswerPuzzles() {
		assertThat(handler.type()).isEqualTo(PuzzleType.TEXT_ANSWER);
	}

	@Test
	void correctAnswerSolvesPuzzle() {
		AttemptOutcome outcome = handler.attempt(MEETING, null, MARIA, PuzzleInput.answer("Cologny"));

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.SOLVED);
		assertThat(outcome.progress()).isNull();
	}

	@ParameterizedTest
	@ValueSource(strings = { "  cologny ", "COLOGNY", "Cológny", "κολονι", "ΚΟΛΟΝΊ" })
	void correctAnswerWrittenDifferentlySolvesPuzzle(String answer) {
		assertThat(handler.attempt(MEETING, null, MARIA, PuzzleInput.answer(answer)).result())
			.isEqualTo(AttemptOutcome.Result.SOLVED);
	}

	@Test
	void wrongAnswerIsIncorrectWithMessage() {
		AttemptOutcome outcome = handler.attempt(MEETING, null, MARIA, PuzzleInput.answer("Geneva"));

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.INCORRECT);
		assertThat(outcome.message()).isEqualTo(TextAnswerHandler.WRONG_ANSWER);
		assertThat(outcome.progress()).isNull();
	}

	@Test
	void emptyAnswerIsIncorrectAndAsksForAnswer() {
		AttemptOutcome outcome = handler.attempt(MEETING, null, MARIA, PuzzleInput.answer("   "));

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.INCORRECT);
		assertThat(outcome.message()).isEqualTo(TextAnswerHandler.EMPTY_ANSWER);
		assertThat(handler.attempt(MEETING, null, MARIA, PuzzleInput.action("step")).message())
			.isEqualTo(TextAnswerHandler.EMPTY_ANSWER);
	}

	private static Puzzle puzzle(List<String> accepted) {
		Answer answer = new Answer(accepted, List.of(), List.of(), null);
		return new Puzzle("meeting-location", "letter", PuzzleType.TEXT_ANSWER, "Ο τόπος της συνάντησης",
				"Σε ποιον δήμο;", List.of("letter-1816"), List.of("meeting-place"), List.of(), null,
				List.of(), null, answer, false);
	}

}
