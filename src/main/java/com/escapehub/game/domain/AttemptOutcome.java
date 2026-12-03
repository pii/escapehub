package com.escapehub.game.domain;

/**
 * Το αποτέλεσμα μιας απόπειρας, όπως το αποφασίζει ο τύπος του γρίφου.
 *
 * @param result λύθηκε, λάθος, ή προχώρησε χωρίς να λυθεί ακόμη
 * @param progress η νέα πρόοδος του γρίφου (μορφή που ορίζει ο τύπος), ή {@code null} αν δεν υπάρχει
 * @param message μήνυμα για τον παίκτη
 */
public record AttemptOutcome(Result result, String progress, String message) {

	public enum Result {

		/** Ο γρίφος λύθηκε. */
		SOLVED,

		/** Η απόπειρα ήταν λάθος. Η πρόοδος μπορεί να μηδενίστηκε. */
		INCORRECT,

		/** Η απόπειρα ήταν σωστή αλλά ο γρίφος χρειάζεται κι άλλα βήματα. */
		PROGRESS

	}

	public static AttemptOutcome solved(String message) {
		return new AttemptOutcome(Result.SOLVED, null, message);
	}

	public static AttemptOutcome incorrect(String progress, String message) {
		return new AttemptOutcome(Result.INCORRECT, progress, message);
	}

	public static AttemptOutcome progress(String progress, String message) {
		return new AttemptOutcome(Result.PROGRESS, progress, message);
	}

}
