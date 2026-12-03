package com.escapehub.game.domain;

/**
 * Η απόπειρα δεν είναι έγκυρη για αυτόν τον γρίφο, π.χ. ενέργεια που δεν υπάρχει στο {@code actions} του. Δεν
 * είναι «λάθος απάντηση»: δεν καταγράφεται ως απόπειρα και δεν αλλάζει την πρόοδο. Το {@code PuzzleService} την
 * επιστρέφει ως 400.
 *
 * <p>Ένας {@link PuzzleHandler} τη χρησιμοποιεί για δεδομένα που δεν θα μπορούσε να στείλει η φόρμα του γρίφου.
 */
public class InvalidAttemptException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public InvalidAttemptException(String message) {
		super(message);
	}

}
