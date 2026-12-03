package com.escapehub.game.web;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import com.escapehub.game.domain.AttemptOutcome;
import com.escapehub.game.domain.PuzzleHandler;
import com.escapehub.game.domain.PuzzleInput;
import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.user.PlayerId;

/**
 * Απλές υλοποιήσεις τύπων γρίφων μόνο για τους ελέγχους του μηχανισμού (#35). Οι πραγματικές είναι στα #37–#39.
 * <ul>
 * <li>{@code SEQUENCE}: η ενέργεια {@code step} προχωρά, μετά από δύο βήματα ο γρίφος λύνεται. Η {@code wrong}
 * μηδενίζει την πρόοδο.</li>
 * <li>{@code TEXT_ANSWER}: δεν υπάρχει εδώ. Οι έλεγχοι χρησιμοποιούν τον πραγματικό
 * {@code TextAnswerHandler} (#36).</li>
 * </ul>
 */
@TestConfiguration(proxyBeanMethods = false)
class TestPuzzleHandlers {

	@Bean
	PuzzleHandler testSequenceHandler() {
		return new PuzzleHandler() {

			@Override
			public PuzzleType type() {
				return PuzzleType.SEQUENCE;
			}

			@Override
			public AttemptOutcome attempt(Puzzle puzzle, String progress, PlayerId player,
					PuzzleInput input) {
				if (!"step".equals(input.action())) {
					return AttemptOutcome.incorrect("", null);
				}
				// Ο πρώτος σωστός «step» αφήνει πρόοδο, ο δεύτερος λύνει τον γρίφο.
				boolean first = (progress == null || progress.isEmpty());
				return first ? AttemptOutcome.progress("step", null) : AttemptOutcome.solved(null);
			}

		};
	}

}
