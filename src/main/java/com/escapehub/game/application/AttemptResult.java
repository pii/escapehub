package com.escapehub.game.application;

import java.util.List;

import com.escapehub.game.domain.AttemptOutcome;

/**
 * Αποτέλεσμα μιας απόπειρας σε γρίφο.
 *
 * @param puzzle ο γρίφος μετά την απόπειρα
 * @param result λύθηκε, λάθος ή πρόοδος
 * @param message μήνυμα για τον παίκτη
 * @param revealed τα ids των στοιχείων που μπήκαν στο ημερολόγιο (κενό αν ο γρίφος δεν λύθηκε)
 * @param completesMission {@code true} αν λύθηκε ο γρίφος που ολοκληρώνει την αποστολή. Την ολοκλήρωση την
 *     κάνει το #40.
 */
public record AttemptResult(PuzzleView puzzle, AttemptOutcome.Result result, String message, List<String> revealed,
		boolean completesMission) {

	public AttemptResult {
		revealed = List.copyOf(revealed);
	}

}
