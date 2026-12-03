package com.escapehub.game.domain;

import java.util.Set;

import com.escapehub.mission.domain.Puzzle;

/**
 * Οι κανόνες ξεκλειδώματος (US-10). Καθαρή Java, χωρίς Spring.
 */
public final class PuzzleRules {

	private PuzzleRules() {
	}

	/**
	 * Η κατάσταση ενός γρίφου:
	 * <ul>
	 * <li>{@link PuzzleStatus#SOLVED} αν έχει λυθεί,</li>
	 * <li>{@link PuzzleStatus#OPEN} αν όλα τα στοιχεία του {@code unlockedBy} είναι στο ημερολόγιο,</li>
	 * <li>{@link PuzzleStatus#LOCKED} αλλιώς.</li>
	 * </ul>
	 *
	 * @param puzzle ο γρίφος
	 * @param journal τα ids των στοιχείων στο ημερολόγιο της ομάδας
	 * @param solved τα ids των γρίφων που έχουν λυθεί
	 */
	public static PuzzleStatus status(Puzzle puzzle, Set<String> journal, Set<String> solved) {
		if (solved.contains(puzzle.id())) {
			return PuzzleStatus.SOLVED;
		}
		return journal.containsAll(puzzle.unlockedBy()) ? PuzzleStatus.OPEN : PuzzleStatus.LOCKED;
	}

}
