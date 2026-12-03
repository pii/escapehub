package com.escapehub.game.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.escapehub.game.PlaythroughId;
import com.escapehub.game.application.AttemptResult;
import com.escapehub.game.application.EvidenceService;
import com.escapehub.game.application.PlaythroughService;
import com.escapehub.game.application.PuzzleService;
import com.escapehub.game.application.PuzzleView;
import com.escapehub.game.domain.AttemptOutcome;
import com.escapehub.game.domain.PuzzleInput;
import com.escapehub.game.domain.PuzzleStatus;
import com.escapehub.journal.application.JournalService;
import com.escapehub.support.IntegrationTest;
import com.escapehub.support.TestPlayerConfiguration;
import com.escapehub.team.application.TeamDetails;
import com.escapehub.team.application.TeamService;
import com.escapehub.user.PlayerId;
import com.escapehub.user.application.PlayerService;

/**
 * Γρίφοι {@code SEQUENCE} (#37) από άκρη σε άκρη, με τον πραγματικό {@code SequenceHandler}, πραγματική PostgreSQL
 * και τον γρίφο {@code restore-letter} της {@code villa-diodati}. Σωστή σειρά: {@code uv-lamp}, {@code seal},
 * {@code postscript}.
 */
@IntegrationTest
@Import(TestPlayerConfiguration.class)
class SequenceIntegrationTests {

	@Autowired
	private MockMvcTester mvc;

	@Autowired
	private PuzzleService puzzles;

	@Autowired
	private EvidenceService evidence;

	@Autowired
	private JournalService journal;

	@Autowired
	private PlaythroughService playthroughs;

	@Autowired
	private TeamService teams;

	@Autowired
	private PlayerService players;

	@Autowired
	private JdbcTemplate jdbc;

	@Test
	void stepsInCorrectOrderByDifferentMembersSolvePuzzle() {
		Game game = game(1);

		assertThat(step(game.creator(), game, "uv-lamp")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.result")
			.isEqualTo("PROGRESS");
		assertThat(step(game.member(), game, "seal")).hasStatusOk();
		assertThat(step(game.creator(), game, "postscript")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.revealed[0]")
			.isEqualTo("letter-1816");

		assertThat(view(game).status()).isEqualTo(PuzzleStatus.SOLVED);
		assertThat(journal.entry(game.id(), "letter-1816")).isPresent();
	}

	@Test
	void wrongStepInTheMiddleResetsSequenceWithMessage() {
		Game game = game(2);
		puzzles.attempt(game.creator(), game.id(), "restore-letter", PuzzleInput.action("uv-lamp"));

		AttemptResult wrong = puzzles.attempt(game.member(), game.id(), "restore-letter",
				PuzzleInput.action("postscript"));

		assertThat(wrong.result()).isEqualTo(AttemptOutcome.Result.INCORRECT);
		assertThat(wrong.message()).isEqualTo("Λάθος σειρά. Η ακολουθία ξεκινά από την αρχή.");
		assertThat(view(game).progressDescription()).isEmpty();
		assertThat(view(game).status()).isEqualTo(PuzzleStatus.OPEN);
		assertThat(journal.entry(game.id(), "letter-1816")).isEmpty();
	}

	@Test
	void unknownActionIsRejectedWithoutChangingProgress() {
		Game game = game(3);
		puzzles.attempt(game.creator(), game.id(), "restore-letter", PuzzleInput.action("uv-lamp"));

		assertThat(step(game.creator(), game, "hammer")).hasStatus(HttpStatus.BAD_REQUEST);

		assertThat(storedProgress(game)).isEqualTo("uv-lamp");
		assertThat(count("select count(*) from puzzle_attempt where playthrough_id = ?", game)).isEqualTo(1);
	}

	@Test
	void progressIsStoredSharedAndContinuesAfterRestart() {
		Game game = game(4);
		puzzles.attempt(game.creator(), game.id(), "restore-letter", PuzzleInput.action("uv-lamp"));
		puzzles.attempt(game.creator(), game.id(), "restore-letter", PuzzleInput.action("seal"));

		// Η πρόοδος είναι στη βάση, όχι στη μνήμη: ό,τι διαβάζει η εφαρμογή μετά από επανεκκίνηση.
		assertThat(storedProgress(game)).isEqualTo("uv-lamp,seal");
		assertThat(view(game, game.member()).progressDescription())
			.containsExactly("Λάμπα UV", "Αφαίρεση της σφραγίδας");

		AttemptResult last = puzzles.attempt(game.member(), game.id(), "restore-letter",
				PuzzleInput.action("postscript"));
		assertThat(last.result()).isEqualTo(AttemptOutcome.Result.SOLVED);
	}

	@Test
	void twoMembersPressingTheSameStepTogetherDoNotBreakSequence() throws Exception {
		Game game = game(5);
		CountDownLatch start = new CountDownLatch(1);
		ExecutorService pool = Executors.newFixedThreadPool(2);
		try {
			List<Future<AttemptResult>> results = new ArrayList<>();
			for (PlayerId player : List.of(game.creator(), game.member())) {
				results.add(pool.submit(() -> {
					start.await();
					PuzzleInput input = PuzzleInput.action("uv-lamp");
					return puzzles.attempt(player, game.id(), "restore-letter", input);
				}));
			}
			start.countDown();
			for (Future<AttemptResult> result : results) {
				assertThat(result.get().result()).isEqualTo(AttemptOutcome.Result.PROGRESS);
			}
		}
		finally {
			pool.shutdown();
		}

		assertThat(storedProgress(game)).isEqualTo("uv-lamp");
		assertThat(count("select count(*) from puzzle_state where playthrough_id = ?", game)).isEqualTo(1);
	}

	@Test
	void pageShowsActionsInFileOrderStepsDoneAndOnlyTheSequenceForm() throws Exception {
		Game game = game(6);
		puzzles.attempt(game.creator(), game.id(), "restore-letter", PuzzleInput.action("uv-lamp"));

		String html = mvc.get()
			.uri("/playthroughs/" + game.id().value())
			.header(TestPlayerConfiguration.HEADER, String.valueOf(game.creator().value()))
			.exchange()
			.getResponse()
			.getContentAsString(StandardCharsets.UTF_8);

		assertThat(html).contains("Βήματα που έγιναν:");
		assertThat(html.indexOf("value=\"seal\"")).isLessThan(html.indexOf("value=\"postscript\""));
		assertThat(html.indexOf("value=\"postscript\"")).isLessThan(html.indexOf("value=\"uv-lamp\""));
		// Μόνο η φόρμα του SEQUENCE, όχι οι φόρμες των άλλων τύπων κάτω από τον ίδιο γρίφο.
		assertThat(html.split("puzzles/restore-letter/attempts", -1)).hasSize(2);
		assertThat(html).doesNotContain("name=\"answer\"").doesNotContain("Δοκιμή");
	}

	@Test
	void stepsFromPageShowMessages() {
		Game game = game(7);

		assertThat(page(game.creator(), game, "uv-lamp")).hasStatus(HttpStatus.FOUND)
			.flash()
			.containsEntry("message", "Σωστό βήμα (1 από 3). Συνέχισε.");
		assertThat(page(game.creator(), game, "postscript")).hasStatus(HttpStatus.FOUND)
			.flash()
			.containsEntry("error", "Λάθος σειρά. Η ακολουθία ξεκινά από την αρχή.");
		assertThat(page(game.creator(), game, "hammer")).hasStatus(HttpStatus.FOUND)
			.flash()
			.containsEntry("error", "Αυτή η ενέργεια δεν υπάρχει σε αυτόν τον γρίφο.");
	}

	private PuzzleView view(Game game) {
		return view(game, game.creator());
	}

	private PuzzleView view(Game game, PlayerId player) {
		return puzzles.puzzles(player, game.id())
			.stream()
			.filter(puzzle -> puzzle.id().equals("restore-letter"))
			.findFirst()
			.orElseThrow();
	}

	private String storedProgress(Game game) {
		return jdbc.queryForObject("select progress from puzzle_state where playthrough_id = ? "
				+ "and puzzle_id = 'restore-letter'", String.class, game.id().value());
	}

	private int count(String sql, Game game) {
		Integer count = jdbc.queryForObject(sql, Integer.class, game.id().value());
		return (count != null) ? count : 0;
	}

	/**
	 * Ομάδα με δημιουργό και ένα μέλος, ενεργό playthrough της {@code villa-diodati} και ανοιχτό τον γρίφο
	 * {@code restore-letter} (το {@code sealed-letter} είναι στο ημερολόγιο).
	 */
	private Game game(int n) {
		PlayerId creator = players.register("SqCreator" + n).id();
		PlayerId member = players.register("SqMember" + n).id();
		TeamDetails team = teams.create(creator, "Ομάδα ακολουθίας " + n);
		teams.join(member, team.inviteCode());
		PlaythroughId id = playthroughs.start(creator, team.id(), "villa-diodati").playthrough().id();
		evidence.examine(creator, id, "sealed-letter");
		return new Game(id, creator, member);
	}

	private MockMvcTester.MockMvcRequestBuilder step(PlayerId player, Game game, String action) {
		return mvc.post()
			.uri("/api/playthroughs/" + game.id().value() + "/puzzles/restore-letter/attempts")
			.header(TestPlayerConfiguration.HEADER, String.valueOf(player.value()))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"action\": \"" + action + "\"}");
	}

	private MockMvcTester.MockMvcRequestBuilder page(PlayerId player, Game game, String action) {
		return mvc.post()
			.uri("/playthroughs/" + game.id().value() + "/puzzles/restore-letter/attempts")
			.header(TestPlayerConfiguration.HEADER, String.valueOf(player.value()))
			.param("action", action);
	}

	private record Game(PlaythroughId id, PlayerId creator, PlayerId member) {
	}

}
