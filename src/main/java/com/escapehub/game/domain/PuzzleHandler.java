package com.escapehub.game.domain;

import java.util.List;

import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.user.PlayerId;

/**
 * Η συμπεριφορά ενός τύπου γρίφου. Κάθε τύπος ({@code TEXT_ANSWER} #36, {@code SEQUENCE} #37,
 * {@code COOPERATIVE} #38, {@code COMBINATION} #39) έχει μία υλοποίηση.
 *
 * <p>Ο μηχανισμός ({@code PuzzleService}) έχει ήδη ελέγξει ότι ο παίκτης είναι μέλος της ομάδας, ότι η αποστολή
 * δεν έχει ολοκληρωθεί και ότι ο γρίφος είναι ανοιχτός. Η υλοποίηση αποφασίζει μόνο για την απόπειρα. Είναι
 * καθαρή Java, χωρίς Spring, ώστε να ελέγχεται με απλά unit tests και με PIT.
 *
 * <p>Για να ενεργοποιηθεί, η υλοποίηση δηλώνεται ως bean, π.χ. στο {@code PuzzleHandlerConfiguration}.
 */
public interface PuzzleHandler {

	/**
	 * Ο τύπος γρίφου που χειρίζεται.
	 */
	PuzzleType type();

	/**
	 * Αξιολογεί μια απόπειρα.
	 *
	 * @param puzzle ο γρίφος, με τη σωστή απάντηση ({@code puzzle.answer()})
	 * @param progress η αποθηκευμένη πρόοδος του γρίφου για την ομάδα, ή {@code null} αν δεν υπάρχει ακόμη
	 * @param player ο παίκτης που κάνει την απόπειρα
	 * @param input ό,τι έστειλε ο παίκτης
	 * @return το αποτέλεσμα και η νέα πρόοδος
	 */
	AttemptOutcome attempt(Puzzle puzzle, String progress, PlayerId player, PuzzleInput input);

	/**
	 * Η πρόοδος σε μορφή για τον παίκτη, μία γραμμή ανά στοιχείο (π.χ. τα βήματα που έγιναν). Η σελίδα του γρίφου
	 * τη δείχνει δίπλα στη φόρμα. Η προεπιλογή είναι κενή λίστα, για τύπους χωρίς πρόοδο.
	 *
	 * @param puzzle ο γρίφος
	 * @param progress η αποθηκευμένη πρόοδος, ή {@code null}
	 */
	default List<String> progressDescription(Puzzle puzzle, String progress) {
		return List.of();
	}

}
