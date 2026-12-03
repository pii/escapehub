package com.escapehub.game.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.escapehub.common.ConflictException;
import com.escapehub.common.ForbiddenException;
import com.escapehub.game.PlaythroughId;
import com.escapehub.game.application.AttemptResult;
import com.escapehub.game.application.PuzzleService;
import com.escapehub.game.application.PuzzleView;
import com.escapehub.game.domain.AttemptOutcome;
import com.escapehub.game.domain.PuzzleStatus;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.support.TestPlayerConfiguration;
import com.escapehub.user.PlayerId;

@WebMvcTest(PuzzleApiController.class)
@Import(TestPlayerConfiguration.class)
class PuzzleApiControllerTests {

	private static final PlayerId MARIA = new PlayerId(1);

	private static final PlaythroughId PLAYTHROUGH = new PlaythroughId(5);

	private static final PuzzleView BOOK = new PuzzleView("book-title", "Ο σύγχρονος Προμηθέας",
			"Ποιο έτος;", "book", "Το βιβλίο", PuzzleType.TEXT_ANSWER, PuzzleStatus.OPEN, List.of(),
			List.of(), null, null, false, true);

	@Autowired
	private MockMvcTester mvc;

	@MockitoBean
	private PuzzleService puzzles;

	@Test
	void listsPuzzlesWithStatus() {
		when(puzzles.puzzles(MARIA, PLAYTHROUGH)).thenReturn(List.of(BOOK));

		assertThat(mvc.get().uri("/api/playthroughs/5/puzzles").header(TestPlayerConfiguration.HEADER, "1"))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$[0].status")
			.isEqualTo("OPEN");
	}

	@Test
	void attemptReturnsResultAndRevealedEvidence() {
		AttemptResult solved = new AttemptResult(BOOK, AttemptOutcome.Result.SOLVED, "Ο γρίφος λύθηκε!",
				List.of("book-identity"), false);
		when(puzzles.attempt(eq(MARIA), eq(PLAYTHROUGH), eq("book-title"), any())).thenReturn(solved);

		assertThat(attempt("{\"answer\": \"1818\"}"))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.revealed[0]")
			.isEqualTo("book-identity");
	}

	@Test
	void lockedPuzzleIs409ProblemDetail() {
		when(puzzles.attempt(eq(MARIA), eq(PLAYTHROUGH), eq("book-title"), any()))
			.thenThrow(new ConflictException("Ο γρίφος είναι ακόμη κλειδωμένος."));

		assertThat(attempt("{\"answer\": \"1818\"}"))
			.hasStatus(HttpStatus.CONFLICT)
			.hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
	}

	@Test
	void otherTeamIs403() {
		when(puzzles.puzzles(MARIA, PLAYTHROUGH)).thenThrow(new ForbiddenException("Δεν είσαι μέλος."));

		assertThat(mvc.get().uri("/api/playthroughs/5/puzzles").header(TestPlayerConfiguration.HEADER, "1"))
			.hasStatus(HttpStatus.FORBIDDEN);
	}

	@Test
	void withoutPlayerIs401() {
		assertThat(mvc.get().uri("/api/playthroughs/5/puzzles")).hasStatus(HttpStatus.UNAUTHORIZED);
	}

	private MockMvcTester.MockMvcRequestBuilder attempt(String json) {
		return mvc.post()
			.uri("/api/playthroughs/5/puzzles/book-title/attempts")
			.header(TestPlayerConfiguration.HEADER, "1")
			.contentType(MediaType.APPLICATION_JSON)
			.content(json);
	}

}
