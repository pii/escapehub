package com.escapehub.game.domain;

import java.util.Map;

/**
 * Ό,τι έστειλε ο παίκτης σε μια απόπειρα. Κάθε τύπος γρίφου χρησιμοποιεί τα πεδία που χρειάζεται:
 * <ul>
 * <li>{@code answer}: απάντηση κειμένου ({@code TEXT_ANSWER}, {@code COOPERATIVE}),</li>
 * <li>{@code action}: ένα βήμα ({@code SEQUENCE}) ή μια ενέργεια όπως η συνεισφορά ({@code COOPERATIVE}),</li>
 * <li>{@code fields}: τιμές ανά πεδίο ({@code COMBINATION}).</li>
 * </ul>
 */
public record PuzzleInput(String answer, String action, Map<String, String> fields) {

	public PuzzleInput {
		fields = (fields == null) ? Map.of() : Map.copyOf(fields);
	}

	public static PuzzleInput answer(String answer) {
		return new PuzzleInput(answer, null, Map.of());
	}

	public static PuzzleInput action(String action) {
		return new PuzzleInput(null, action, Map.of());
	}

}
