package com.escapehub.game.application;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.escapehub.game.domain.PuzzleHandler;
import com.escapehub.game.domain.SequenceHandler;
import com.escapehub.game.domain.TextAnswerHandler;

/**
 * Εδώ δηλώνονται ως beans οι υλοποιήσεις των τύπων γρίφων ({@link com.escapehub.game.domain.PuzzleHandler}),
 * ώστε το {@code game.domain} να μένει χωρίς Spring. Κάθε issue προσθέτει τη δική του μέθοδο, π.χ.:
 *
 * <pre>{@code
 * @Bean
 * PuzzleHandler textAnswerHandler() {
 *     return new TextAnswerHandler();
 * }
 * }</pre>
 *
 * Τύποι: {@code TEXT_ANSWER} (#36), {@code SEQUENCE} (#37), {@code COOPERATIVE} (#38), {@code COMBINATION} (#39).
 * Ένας γρίφος χωρίς υλοποίηση φαίνεται στη σελίδα, αλλά οι απόπειρες απαντούν 409.
 */
@Configuration(proxyBeanMethods = false)
class PuzzleHandlerConfiguration {

	/**
	 * Γρίφοι με απάντηση κειμένου (#36).
	 */
	@Bean
	PuzzleHandler textAnswerHandler() {
		return new TextAnswerHandler();
	}

	/**
	 * Γρίφοι με ενέργειες σε συγκεκριμένη σειρά (#37).
	 */
	@Bean
	PuzzleHandler sequenceHandler() {
		return new SequenceHandler();
	}

}
