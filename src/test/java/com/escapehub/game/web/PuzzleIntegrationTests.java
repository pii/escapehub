package com.escapehub.game.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import com.escapehub.common.ConflictException;
import com.escapehub.game.PlaythroughId;
import com.escapehub.game.application.AttemptResult;
import com.escapehub.game.application.EvidenceService;
import com.escapehub.game.application.PlaythroughService;
import com.escapehub.game.application.PuzzleService;
import com.escapehub.game.application.PuzzleView;
import com.escapehub.game.domain.AttemptOutcome;
import com.escapehub.game.domain.PuzzleInput;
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
 * Ο μηχανισμός γρίφων (#35) με πραγματική PostgreSQL, την αποστολή {@code villa-diodati} και τους πραγματικούς
 * τύπους {@code TEXT_ANSWER} (#36) και {@code SEQUENCE} (#37). Ο τύπος {@code COOPERATIVE} δεν έχει ακόμη
 * υλοποίηση, για να ελεγχθεί ο «μη διαθέσιμος» τύπος.
 */
@IntegrationTest
@Import(TestPlayerConfiguration.class)
class PuzzleIntegrationTests {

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
	void atStartEveryPuzzleIsLockedUntilObjectsAreExamined() {
		Game game = game(1);

		assertThat(puzzles.puzzles(game.creator(), game.id())).extracting(PuzzleView::status)
			.containsOnly(PuzzleStatus.LOCKED);

		evidence.examine(game.member(), game.id(), "sealed-letter");

		assertThat(status(game, "restore-letter")).isEqualTo(PuzzleStatus.OPEN);
		assertThat(status(game, "meeting-location")).isEqualTo(PuzzleStatus.LOCKED);
	}

	@Test
	void lockedPuzzleRejectsDirectAttemptWithoutChangingState() {
		Game game = game(2);

		assertThat(attempt(game.creator(), game, "restore-letter", "{\"action\": \"uv-lamp\"}"))
			.hasStatus(HttpStatus.CONFLICT);

		assertThat(attempts(game)).isZero();
		assertThat(states(game)).isZero();
	}

	@Test
	void solvingRevealsEvidenceAndUnlocksNextPuzzle() {
		Game game = game(3);
		evidence.examine(game.creator(), game.id(), "sealed-letter");

		AttemptResult first = puzzles.attempt(game.creator(), game.id(), "restore-letter",
				PuzzleInput.action("uv-lamp"));
		assertThat(first.result()).isEqualTo(AttemptOutcome.Result.PROGRESS);
		assertThat(first.puzzle().status()).isEqualTo(PuzzleStatus.OPEN);
		assertThat(first.puzzle().progress()).isEqualTo("uv-lamp");

		puzzles.attempt(game.creator(), game.id(), "restore-letter", PuzzleInput.action("seal"));
		AttemptResult last = puzzles.attempt(game.member(), game.id(), "restore-letter",
				PuzzleInput.action("postscript"));
		assertThat(last.result()).isEqualTo(AttemptOutcome.Result.SOLVED);
		assertThat(last.revealed()).containsExactly("letter-1816");

		assertThat(journal.entry(game.id(), "letter-1816")).map(JournalEntry::addedBy).contains(game.member());
		assertThat(status(game, "restore-letter")).isEqualTo(PuzzleStatus.SOLVED);
		assertThat(status(game, "meeting-location")).isEqualTo(PuzzleStatus.OPEN);
	}

	@Test
	void solvedPuzzleRejectsFurtherAttempts() {
		Game game = game(4);
		evidence.examine(game.creator(), game.id(), "book-spine");
		puzzles.attempt(game.creator(), game.id(), "book-title", PuzzleInput.answer("Frankenstein"));

		assertThatThrownBy(() -> puzzles.attempt(game.creator(), game.id(), "book-title",
				PuzzleInput.answer("Frankenstein")))
			.isInstanceOf(ConflictException.class);
		assertThat(attempt(game.member(), game, "book-title", "{\"answer\": \"Frankenstein\"}"))
			.hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void wrongAnswerIsRecordedAndPuzzleStaysOpen() {
		Game game = game(5);
		evidence.examine(game.creator(), game.id(), "book-spine");

		assertThat(attempt(game.creator(), game, "book-title", "{\"answer\": \"1820\"}"))
			.hasStatusOk()
			.bodyJson()
			.extractingPath("$.result")
			.isEqualTo("INCORRECT");

		assertThat(attempts(game)).isEqualTo(1);
		assertThat(status(game, "book-title")).isEqualTo(PuzzleStatus.OPEN);
	}

	@Test
	void progressSurvivesAndIsSharedByTheTeam() {
		Game game = game(6);
		evidence.examine(game.creator(), game.id(), "sealed-letter");
		puzzles.attempt(game.creator(), game.id(), "restore-letter", PuzzleInput.action("uv-lamp"));

		String sql = "select progress from puzzle_state where playthrough_id = ? "
				+ "and puzzle_id = 'restore-letter'";
		String stored = jdbc.queryForObject(sql, String.class, game.id().value());
		assertThat(stored).isEqualTo("uv-lamp");
		assertThat(puzzles.puzzles(game.member(), game.id()))
			.filteredOn(puzzle -> puzzle.id().equals("restore-letter"))
			.singleElement()
			.extracting(PuzzleView::progress)
			.isEqualTo("uv-lamp");
	}

	@Test
	void puzzleTypeWithoutImplementationIsShownButNotPlayable() {
		Game game = game(7);
		evidence.examine(game.creator(), game.id(), "portrait-back");

		PuzzleView portrait = puzzles.puzzles(game.creator(), game.id())
			.stream()
			.filter(puzzle -> puzzle.id().equals("portrait-sitter"))
			.findFirst()
			.orElseThrow();
		assertThat(portrait.status()).isEqualTo(PuzzleStatus.OPEN);
		assertThat(portrait.supported()).isFalse();
		assertThat(attempt(game.creator(), game, "portrait-sitter", "{\"answer\": \"x\"}"))
			.hasStatus(HttpStatus.CONFLICT);
	}

	@Test
	void nonMemberGets403AndUnknownPuzzle404() {
		Game game = game(8);
		PlayerId outsider = players.register("PzOutsider8").id();

		assertThat(get(outsider, "/api/playthroughs/" + game.id().value() + "/puzzles"))
			.hasStatus(HttpStatus.FORBIDDEN);
		assertThat(attempt(outsider, game, "restore-letter", "{\"action\": \"uv-lamp\"}"))
			.hasStatus(HttpStatus.FORBIDDEN);
		assertThat(attempt(game.creator(), game, "no-such-puzzle", "{}")).hasStatus(HttpStatus.NOT_FOUND);
	}

	@Test
	void apiListsPuzzlesWithoutAnswers() {
		Game game = game(9);

		assertThat(get(game.creator(), "/api/playthroughs/" + game.id().value() + "/puzzles"))
			.hasStatusOk()
			.bodyText()
			.contains("restore-letter")
			.doesNotContain("uv-lamp\",\"seal\"")
			.doesNotContain("Cologny")
			.doesNotContain("\"answer\"");
	}

	@Test
	void pageShowsPuzzlesAndAcceptsAttempts() {
		Game game = game(10);
		evidence.examine(game.creator(), game.id(), "book-spine");

		assertThat(get(game.creator(), "/playthroughs/" + game.id().value()))
			.hasStatusOk()
			.bodyText()
			.contains("Γρίφοι")
			.contains("Ανοιχτός")
			.contains("Κλειδωμένος");
		assertThat(mvc.post()
			.uri("/playthroughs/" + game.id().value() + "/puzzles/book-title/attempts")
			.header(TestPlayerConfiguration.HEADER, String.valueOf(game.creator().value()))
			.param("answer", "Frankenstein"))
			.hasStatus(HttpStatus.FOUND)
			.hasRedirectedUrl("/playthroughs/" + game.id().value());
		assertThat(status(game, "book-title")).isEqualTo(PuzzleStatus.SOLVED);
	}

	private PuzzleStatus status(Game game, String puzzleId) {
		return puzzles.puzzles(game.creator(), game.id())
			.stream()
			.filter(puzzle -> puzzle.id().equals(puzzleId))
			.findFirst()
			.orElseThrow()
			.status();
	}

	private int attempts(Game game) {
		return count("select count(*) from puzzle_attempt where playthrough_id = ?", game);
	}

	private int states(Game game) {
		return count("select count(*) from puzzle_state where playthrough_id = ?", game);
	}

	private int count(String sql, Game game) {
		Integer count = jdbc.queryForObject(sql, Integer.class, game.id().value());
		return (count != null) ? count : 0;
	}

	/**
	 * Ομάδα με δημιουργό και ένα μέλος, και ενεργό playthrough της {@code villa-diodati}.
	 */
	private Game game(int n) {
		PlayerId creator = players.register("PzCreator" + n).id();
		PlayerId member = players.register("PzMember" + n).id();
		TeamDetails team = teams.create(creator, "Ομάδα γρίφων " + n);
		teams.join(member, team.inviteCode());
		PlaythroughId id = playthroughs.start(creator, team.id(), "villa-diodati").playthrough().id();
		return new Game(id, creator, member);
	}

	private MockMvcTester.MockMvcRequestBuilder attempt(PlayerId player, Game game, String puzzleId, String json) {
		return mvc.post()
			.uri("/api/playthroughs/" + game.id().value() + "/puzzles/" + puzzleId + "/attempts")
			.header(TestPlayerConfiguration.HEADER, String.valueOf(player.value()))
			.contentType(MediaType.APPLICATION_JSON)
			.content(json);
	}

	private MockMvcTester.MockMvcRequestBuilder get(PlayerId player, String uri) {
		return mvc.get().uri(uri).header(TestPlayerConfiguration.HEADER, String.valueOf(player.value()));
	}

	private record Game(PlaythroughId id, PlayerId creator, PlayerId member) {
	}

}
