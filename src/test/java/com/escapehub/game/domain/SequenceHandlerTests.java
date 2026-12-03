package com.escapehub.game.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.escapehub.mission.domain.Answer;
import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleAction;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.user.PlayerId;

class SequenceHandlerTests {

	private static final PlayerId MARIA = new PlayerId(1);

	/** Όπως το {@code restore-letter}: οι ενέργειες με άλλη σειρά από τη σωστή. */
	private static final Puzzle LETTER = puzzle(List.of("uv-lamp", "seal", "postscript"));

	private final SequenceHandler handler = new SequenceHandler();

	@Test
	void handlesSequencePuzzles() {
		assertThat(handler.type()).isEqualTo(PuzzleType.SEQUENCE);
	}

	@Test
	void firstCorrectStepStartsProgress() {
		AttemptOutcome outcome = handler.attempt(LETTER, null, MARIA, PuzzleInput.action("uv-lamp"));

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.PROGRESS);
		assertThat(outcome.progress()).isEqualTo("uv-lamp");
		assertThat(outcome.message()).isEqualTo("Σωστό βήμα (1 από 3). Συνέχισε.");
	}

	@Test
	void nextCorrectStepExtendsProgress() {
		AttemptOutcome outcome = handler.attempt(LETTER, "uv-lamp", MARIA, PuzzleInput.action("seal"));

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.PROGRESS);
		assertThat(outcome.progress()).isEqualTo("uv-lamp,seal");
	}

	@Test
	void lastCorrectStepSolvesPuzzle() {
		PuzzleInput last = PuzzleInput.action("postscript");
		AttemptOutcome outcome = handler.attempt(LETTER, "uv-lamp,seal", MARIA, last);

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.SOLVED);
	}

	@Test
	void wrongStepInTheMiddleResetsSequence() {
		AttemptOutcome outcome = handler.attempt(LETTER, "uv-lamp", MARIA, PuzzleInput.action("postscript"));

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.INCORRECT);
		assertThat(outcome.progress()).isEmpty();
		assertThat(outcome.message()).isEqualTo(SequenceHandler.WRONG_STEP);
	}

	@Test
	void wrongFirstStepIsIncorrect() {
		assertThat(handler.attempt(LETTER, null, MARIA, PuzzleInput.action("seal")).result())
			.isEqualTo(AttemptOutcome.Result.INCORRECT);
	}

	@Test
	void repeatingTheStepJustDoneKeepsProgress() {
		AttemptOutcome outcome = handler.attempt(LETTER, "uv-lamp", MARIA, PuzzleInput.action("uv-lamp"));

		assertThat(outcome.result()).isEqualTo(AttemptOutcome.Result.PROGRESS);
		assertThat(outcome.progress()).isNull();
		assertThat(outcome.message()).isEqualTo(SequenceHandler.ALREADY_DONE);
	}

	@Test
	void stepThatRepeatsInTheAnswerIsNotTreatedAsDuplicate() {
		Puzzle twice = puzzle(List.of("uv-lamp", "uv-lamp", "seal"));

		AttemptOutcome outcome = handler.attempt(twice, "uv-lamp", MARIA, PuzzleInput.action("uv-lamp"));

		assertThat(outcome.progress()).isEqualTo("uv-lamp,uv-lamp");
	}

	@Test
	void unknownOrMissingActionIsRejected() {
		assertThatThrownBy(() -> handler.attempt(LETTER, "uv-lamp", MARIA, PuzzleInput.action("hammer")))
			.isInstanceOf(InvalidAttemptException.class)
			.hasMessage(SequenceHandler.UNKNOWN_ACTION);
		assertThatThrownBy(() -> handler.attempt(LETTER, null, MARIA, PuzzleInput.answer("uv-lamp")))
			.isInstanceOf(InvalidAttemptException.class);
	}

	@Test
	void progressIsDescribedWithActionTitlesInOrderDone() {
		assertThat(handler.progressDescription(LETTER, "uv-lamp,seal"))
			.containsExactly("Λάμπα UV", "Αφαίρεση της σφραγίδας");
		assertThat(handler.progressDescription(LETTER, null)).isEmpty();
		assertThat(handler.progressDescription(LETTER, "")).isEmpty();
	}

	private static Puzzle puzzle(List<String> steps) {
		List<PuzzleAction> actions = List.of(new PuzzleAction("seal", "Αφαίρεση της σφραγίδας"),
				new PuzzleAction("postscript", "Ανάγνωση του υστερόγραφου"),
				new PuzzleAction("uv-lamp", "Λάμπα UV"));
		Answer answer = new Answer(List.of(), steps, List.of(), null);
		return new Puzzle("restore-letter", "letter", PuzzleType.SEQUENCE, "Αποκατάσταση της επιστολής",
				null, List.of("sealed-letter"), List.of("letter-1816"), actions, null, List.of(), null,
				answer, false);
	}

}
