package com.escapehub.game.domain;

/**
 * Η κατάσταση ενός γρίφου σε ένα playthrough.
 */
public enum PuzzleStatus {

	/** Λείπει από το ημερολόγιο κάποιο στοιχείο του {@code unlockedBy}. */
	LOCKED("Κλειδωμένος"),

	/** Όλα τα στοιχεία του {@code unlockedBy} είναι στο ημερολόγιο. Δέχεται απόπειρες. */
	OPEN("Ανοιχτός"),

	/** Λύθηκε. Τα στοιχεία του {@code reveals} μπήκαν στο ημερολόγιο. */
	SOLVED("Λύθηκε");

	private final String label;

	PuzzleStatus(String label) {
		this.label = label;
	}

	public String label() {
		return label;
	}

}
