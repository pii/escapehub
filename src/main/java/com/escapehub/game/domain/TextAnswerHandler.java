package com.escapehub.game.domain;

import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.user.PlayerId;

/**
 * Γρίφοι {@code TEXT_ANSWER} (US-12, #36): ο παίκτης γράφει μια απάντηση και λύνει τον γρίφο αν ταιριάζει με
 * κάποια από τις αποδεκτές απαντήσεις της αποστολής ({@code answer.accepted}). Η σύγκριση γίνεται με το
 * {@link AnswerNormalizer}, μόνο με τις τιμές του αρχείου και χωρίς κλήση σε εξωτερικό API.
 *
 * <p>Δεν κρατά πρόοδο: κάθε απόπειρα είναι ανεξάρτητη.
 */
public class TextAnswerHandler implements PuzzleHandler {

	static final String EMPTY_ANSWER = "Γράψε μια απάντηση.";

	static final String WRONG_ANSWER = "Δεν είναι σωστή απάντηση. Δοκίμασε ξανά.";

	@Override
	public PuzzleType type() {
		return PuzzleType.TEXT_ANSWER;
	}

	@Override
	public AttemptOutcome attempt(Puzzle puzzle, String progress, PlayerId player, PuzzleInput input) {
		if (AnswerNormalizer.normalize(input.answer()).isEmpty()) {
			return AttemptOutcome.incorrect(null, EMPTY_ANSWER);
		}
		if (AnswerNormalizer.matchesAny(input.answer(), puzzle.answer().accepted())) {
			return AttemptOutcome.solved(null);
		}
		return AttemptOutcome.incorrect(null, WRONG_ANSWER);
	}

}
