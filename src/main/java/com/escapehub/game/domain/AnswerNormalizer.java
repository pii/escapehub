package com.escapehub.game.domain;

import java.text.Normalizer;
import java.util.Collection;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Κανονικοποίηση απαντήσεων πριν από τη σύγκριση: αγνοεί κεφαλαία-πεζά, τόνους και διαλυτικά, και τα κενά στην
 * αρχή, στο τέλος και ενδιάμεσα. Έτσι τα «  cologny », «COLOGNY» και «Cológny» είναι ίδια με το «Cologny», και το
 * «ΦΡΑΝΚΕΝΣΤΑΪΝ» με το «Φρανκενστάιν».
 *
 * <p>Κοινή για όλους τους τύπους γρίφων με κείμενο ({@code TEXT_ANSWER} #36, {@code COMBINATION} #39,
 * {@code COOPERATIVE} #38). Καθαρή Java, χωρίς Spring.
 */
public final class AnswerNormalizer {

	private static final Pattern MARKS = Pattern.compile("\\p{M}+");

	private static final Pattern SPACES = Pattern.compile("\\s+");

	private AnswerNormalizer() {
	}

	/**
	 * Η κανονική μορφή μιας απάντησης: χωρίς διακριτικά, με πεζά, χωρίς κενά στην αρχή και στο τέλος, και με ένα
	 * κενό ανάμεσα στις λέξεις. Το τελικό «ς» γίνεται «σ», ώστε να μη μετράει πώς γράφτηκε το κεφαλαίο «Σ».
	 * Για {@code null} επιστρέφει κενό κείμενο.
	 */
	public static String normalize(String answer) {
		if (answer == null) {
			return "";
		}
		String withoutMarks = MARKS.matcher(Normalizer.normalize(answer, Normalizer.Form.NFD)).replaceAll("");
		String lower = withoutMarks.toLowerCase(Locale.ROOT).replace('ς', 'σ');
		return SPACES.matcher(lower.strip()).replaceAll(" ");
	}

	/**
	 * {@code true} αν η απάντηση, κανονικοποιημένη, είναι ίδια με κάποια από τις αποδεκτές. Κενή απάντηση δεν
	 * γίνεται ποτέ δεκτή.
	 */
	public static boolean matchesAny(String answer, Collection<String> accepted) {
		String given = normalize(answer);
		if (given.isEmpty()) {
			return false;
		}
		return accepted.stream().map(AnswerNormalizer::normalize).anyMatch(given::equals);
	}

}
