package com.escapehub.game.application;

import java.util.List;

import com.escapehub.game.domain.PuzzleStatus;
import com.escapehub.mission.domain.PuzzleAction;
import com.escapehub.mission.domain.PuzzleField;
import com.escapehub.mission.domain.PuzzleType;

/**
 * Ένας γρίφος όπως τον βλέπουν τα μέλη της ομάδας. Δεν περιέχει ποτέ τη σωστή απάντηση.
 *
 * @param supported {@code true} αν υπάρχει υλοποίηση για τον τύπο του γρίφου
 */
public record PuzzleView(String id, String title, String prompt, String path, String pathTitle, PuzzleType type,
		PuzzleStatus status, List<PuzzleAction> actions, List<PuzzleField> fields, Integer contributors,
		String progress, boolean completesMission, boolean supported) {

	public PuzzleView {
		actions = List.copyOf(actions);
		fields = List.copyOf(fields);
	}

	public boolean isOpen() {
		return status == PuzzleStatus.OPEN;
	}

}
