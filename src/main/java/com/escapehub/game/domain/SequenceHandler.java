package com.escapehub.game.domain;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleAction;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.user.PlayerId;

/**
 * Γρίφοι {@code SEQUENCE} (US-13, #37): οι ενέργειες του γρίφου ({@code actions}) πρέπει να γίνουν με τη σειρά του
 * {@code answer.steps}. Κάθε σωστό βήμα προστίθεται στην πρόοδο, που είναι κοινή για την ομάδα: το επόμενο βήμα
 * μπορεί να το κάνει οποιοδήποτε μέλος. Μετά το τελευταίο βήμα ο γρίφος λύνεται. Ένα λάθος βήμα μηδενίζει την
 * ακολουθία.
 *
 * <p>Η πρόοδος είναι τα ids των σωστών βημάτων μέχρι τώρα, χωρισμένα με κόμμα (π.χ. {@code uv-lamp,seal}).
 *
 * <p>Αν κάποιος πατήσει ξανά το βήμα που μόλις έγινε (π.χ. δύο μέλη πατούν το ίδιο κουμπί σχεδόν μαζί), η
 * ακολουθία δεν μηδενίζεται: το βήμα έχει ήδη γίνει.
 */
public class SequenceHandler implements PuzzleHandler {

	static final String UNKNOWN_ACTION = "Αυτή η ενέργεια δεν υπάρχει σε αυτόν τον γρίφο.";

	static final String WRONG_STEP = "Λάθος σειρά. Η ακολουθία ξεκινά από την αρχή.";

	static final String ALREADY_DONE = "Αυτό το βήμα έχει ήδη γίνει. Συνέχισε με το επόμενο.";

	private static final String SEPARATOR = ",";

	@Override
	public PuzzleType type() {
		return PuzzleType.SEQUENCE;
	}

	@Override
	public AttemptOutcome attempt(Puzzle puzzle, String progress, PlayerId player, PuzzleInput input) {
		String action = input.action();
		boolean known = puzzle.actions().stream().map(PuzzleAction::id).anyMatch(id -> id.equals(action));
		if (!known) {
			throw new InvalidAttemptException(UNKNOWN_ACTION);
		}
		List<String> steps = puzzle.answer().steps();
		List<String> done = done(progress);
		if (done.size() < steps.size() && steps.get(done.size()).equals(action)) {
			List<String> next = new ArrayList<>(done);
			next.add(action);
			if (next.size() == steps.size()) {
				return AttemptOutcome.solved(null);
			}
			return AttemptOutcome.progress(String.join(SEPARATOR, next),
					"Σωστό βήμα (" + next.size() + " από " + steps.size() + "). Συνέχισε.");
		}
		if (!done.isEmpty() && done.get(done.size() - 1).equals(action)) {
			return AttemptOutcome.progress(null, ALREADY_DONE);
		}
		return AttemptOutcome.incorrect("", WRONG_STEP);
	}

	/**
	 * Οι τίτλοι των βημάτων που έχουν γίνει, με τη σειρά που έγιναν.
	 */
	@Override
	public List<String> progressDescription(Puzzle puzzle, String progress) {
		Map<String, String> titles = puzzle.actions()
			.stream()
			.collect(Collectors.toMap(PuzzleAction::id, PuzzleAction::title, (first, second) -> first));
		return done(progress).stream().map(id -> titles.getOrDefault(id, id)).toList();
	}

	private static List<String> done(String progress) {
		if (progress == null || progress.isBlank()) {
			return List.of();
		}
		return Arrays.stream(progress.split(SEPARATOR))
			.map(String::strip)
			.filter(Predicate.not(String::isEmpty))
			.toList();
	}

}
