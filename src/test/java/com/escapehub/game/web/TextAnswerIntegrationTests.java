package com.escapehub.game.web;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.escapehub.game.PlaythroughId;
import com.escapehub.game.application.EvidenceService;
import com.escapehub.game.application.PlaythroughService;
import com.escapehub.game.application.PuzzleService;
import com.escapehub.game.application.PuzzleView;
import com.escapehub.game.domain.PuzzleStatus;
import com.escapehub.journal.application.JournalEntry;
import com.escapehub.journal.application.JournalService;
import com.escapehub.support.IntegrationTest;
import com.escapehub.support.TestPlayerConfiguration;
import com.escapehub.team.application.TeamDetails;
import com.escapehub.team.application.TeamService;
import com.escapehub.user.PlayerId;
import com.escapehub.user.application.PlayerService;

/**
 * Γρίφοι {@code TEXT_ANSWER} (#36) από άκρη σε άκρη, με τον πραγματικό {@code TextAnswerHandler}, πραγματική
 * PostgreSQL και τους γρίφους {@code book-title} και {@code meeting-location} της {@code villa-diodati}.
 */
@IntegrationTest
@Import(TestPlayerConfiguration.class)
class TextAnswerIntegrationTests {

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
	void correctAnswerSolvesPuzzleAndRevealsEvidence() {
		Game game = game(1);
		evidence.examine(game.creator(), game.id(), "book-spine");

		assertThat(attempt(game.member(), game, "book-title", "Frankenstein"))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.result")
			.isEqualTo("SOLVED");

		assertThat(status(game, "book-title")).isEqualTo(PuzzleStatus.SOLVED);
		assertThat(journal.entry(game.id(), "book-identity")).map(JournalEntry::addedBy)
			.contains(game.member());
	}

	@Test
	void answerWrittenDifferentlyIsAccepted() {
		Game game = game(2);
		evidence.examine(game.creator(), game.id(), "book-spine");

		assertThat(attempt(game.creator(), game, "book-title", "  ΦΡΑΝΚΕΝΣΤΑΪΝ "))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.result")
			.isEqualTo("SOLVED");
	}

	@Test
	void wrongAnswerShowsMessageKeepsPuzzleOpenAndIsRecorded() {
		Game game = game(3);
		evidence.examine(game.creator(), game.id(), "book-spine");

		assertThat(attempt(game.creator(), game, "book-title", "Dracula"))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.message")
			.isEqualTo("Δεν είναι σωστή απάντηση. Δοκίμασε ξανά.");

		assertThat(status(game, "book-title")).isEqualTo(PuzzleStatus.OPEN);
		assertThat(journal.entry(game.id(), "book-identity")).isEmpty();
		Integer attempts = jdbc.queryForObject(
				"select count(*) from puzzle_attempt where playthrough_id = ? and result = 'INCORRECT'",
				Integer.class, game.id().value());
		assertThat(attempts).isEqualTo(1);
	}

	@Test
	void meetingLocationOpensAfterLetterAndAcceptsGreekAnswer() {
		Game game = game(4);
		journal.record(game.id(), "letter-1816", game.creator());

		assertThat(attempt(game.creator(), game, "meeting-location", "κολονι")).hasStatusOk()
			.bodyJson()
			.extractingPath("$.revealed[0]")
			.isEqualTo("meeting-place");
	}

	@Test
	void pageShowsQuestionAndAnswerFieldAndSolvesFromForm() {
		Game game = game(5);
		evidence.examine(game.creator(), game.id(), "book-spine");

		assertThat(page(game.creator(), game))
			.hasStatusOk()
			.bodyText()
			.contains("Ποιο βιβλίο έχει τον υπότιτλο «The Modern Prometheus»;")
			.contains("name=\"answer\"");

		assertThat(mvc.post()
			.uri("/playthroughs/" + game.id().value() + "/puzzles/book-title/attempts")
			.header(TestPlayerConfiguration.HEADER, String.valueOf(game.creator().value()))
			.param("answer", "frankenstein"))
			.hasStatus(HttpStatus.FOUND)
			.flash()
			.containsEntry("message", "Ο γρίφος λύθηκε!");
		assertThat(status(game, "book-title")).isEqualTo(PuzzleStatus.SOLVED);
	}

	@Test
	void wrongAnswerFromFormShowsError() {
		Game game = game(6);
		evidence.examine(game.creator(), game.id(), "book-spine");

		assertThat(mvc.post()
			.uri("/playthroughs/" + game.id().value() + "/puzzles/book-title/attempts")
			.header(TestPlayerConfiguration.HEADER, String.valueOf(game.creator().value()))
			.param("answer", "Dracula"))
			.hasStatus(HttpStatus.FOUND)
			.flash()
			.containsEntry("error", "Δεν είναι σωστή απάντηση. Δοκίμασε ξανά.");
	}

	private PuzzleStatus status(Game game, String puzzleId) {
		return puzzles.puzzles(game.creator(), game.id())
			.stream()
			.filter(puzzle -> puzzle.id().equals(puzzleId))
			.findFirst()
			.map(PuzzleView::status)
			.orElseThrow();
	}

	/**
	 * Ομάδα με δημιουργό και ένα μέλος, και ενεργό playthrough της {@code villa-diodati}.
	 */
	private Game game(int n) {
		PlayerId creator = players.register("TaCreator" + n).id();
		PlayerId member = players.register("TaMember" + n).id();
		TeamDetails team = teams.create(creator, "Ομάδα απαντήσεων " + n);
		teams.join(member, team.inviteCode());
		PlaythroughId id = playthroughs.start(creator, team.id(), "villa-diodati").playthrough().id();
		return new Game(id, creator, member);
	}

	private MockMvcTester.MockMvcRequestBuilder attempt(PlayerId player, Game game, String puzzleId,
			String answer) {
		return mvc.post()
			.uri("/api/playthroughs/" + game.id().value() + "/puzzles/" + puzzleId + "/attempts")
			.header(TestPlayerConfiguration.HEADER, String.valueOf(player.value()))
			.contentType(MediaType.APPLICATION_JSON)
			.content("{\"answer\": \"" + answer + "\"}");
	}

	private MockMvcTester.MockMvcRequestBuilder page(PlayerId player, Game game) {
		return mvc.get()
			.uri("/playthroughs/" + game.id().value())
			.header(TestPlayerConfiguration.HEADER, String.valueOf(player.value()));
	}

	private record Game(PlaythroughId id, PlayerId creator, PlayerId member) {
	}

}
