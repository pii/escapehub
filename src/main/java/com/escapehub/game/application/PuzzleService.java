package com.escapehub.game.application;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import com.escapehub.common.BadRequestException;
import com.escapehub.common.ConflictException;
import com.escapehub.common.NotFoundException;
import com.escapehub.game.PlaythroughId;
import com.escapehub.game.domain.AttemptOutcome;
import com.escapehub.game.domain.InvalidAttemptException;
import com.escapehub.game.domain.PuzzleHandler;
import com.escapehub.game.domain.PuzzleInput;
import com.escapehub.game.domain.PuzzleRules;
import com.escapehub.game.domain.PuzzleStatus;
import com.escapehub.game.infrastructure.PuzzleAttemptEntity;
import com.escapehub.game.infrastructure.PuzzleAttemptRepository;
import com.escapehub.game.infrastructure.PuzzleStateEntity;
import com.escapehub.game.infrastructure.PuzzleStateRepository;
import com.escapehub.journal.application.JournalEntry;
import com.escapehub.journal.application.JournalService;
import com.escapehub.mission.application.MissionCatalog;
import com.escapehub.mission.domain.Mission;
import com.escapehub.mission.domain.MissionPath;
import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleType;
import com.escapehub.user.PlayerId;

/**
 * Ο μηχανισμός γρίφων (US-10, #35): κατάσταση, κανόνες ξεκλειδώματος και απόπειρες.
 *
 * <p>Σε κάθε απόπειρα ελέγχει ότι ο παίκτης είναι μέλος της ομάδας (403), ότι η αποστολή δεν έχει ολοκληρωθεί
 * και ότι ο γρίφος είναι ανοιχτός και άλυτος (409). Την απόπειρα την αξιολογεί ο {@link PuzzleHandler} του τύπου
 * του γρίφου. Όταν ο γρίφος λύνεται, τα στοιχεία του {@code reveals} μπαίνουν στο ημερολόγιο με τον παίκτη που τον
 * έλυσε, και έτσι ξεκλειδώνονται οι επόμενοι γρίφοι.
 */
@Service
public class PuzzleService {

	static final String PUZZLE_NOT_FOUND = "Ο γρίφος δεν βρέθηκε.";

	static final String LOCKED = "Ο γρίφος είναι ακόμη κλειδωμένος.";

	static final String ALREADY_SOLVED = "Ο γρίφος έχει ήδη λυθεί.";

	static final String COMPLETED = "Η αποστολή έχει ολοκληρωθεί.";

	static final String UNSUPPORTED = "Αυτός ο τύπος γρίφου δεν είναι ακόμη διαθέσιμος.";

	static final String SOLVED_MESSAGE = "Ο γρίφος λύθηκε!";

	static final String INCORRECT_MESSAGE = "Δεν είναι σωστό. Δοκίμασε ξανά.";

	static final String PROGRESS_MESSAGE = "Σωστό βήμα. Συνέχισε.";

	static final int MAX_TRIES = 3;

	private final PlaythroughService playthroughs;

	private final MissionCatalog missions;

	private final JournalService journal;

	private final PuzzleStateRepository states;

	private final PuzzleAttemptRepository attempts;

	private final ObjectProvider<PuzzleHandler> handlers;

	private final TransactionTemplate transactions;

	public PuzzleService(PlaythroughService playthroughs, MissionCatalog missions, JournalService journal,
			PuzzleStateRepository states, PuzzleAttemptRepository attempts,
			ObjectProvider<PuzzleHandler> handlers, PlatformTransactionManager transactionManager) {
		this.transactions = new TransactionTemplate(transactionManager);
		this.playthroughs = playthroughs;
		this.missions = missions;
		this.journal = journal;
		this.states = states;
		this.attempts = attempts;
		this.handlers = handlers;
	}

	/**
	 * Οι γρίφοι της αποστολής με την κατάστασή τους για την ομάδα, με τη σειρά του αρχείου.
	 */
	@Transactional(readOnly = true)
	public List<PuzzleView> puzzles(PlayerId player, PlaythroughId id) {
		PlaythroughDetails playthrough = playthroughs.details(player, id);
		Mission mission = missions.get(playthrough.missionId());
		Set<String> inJournal = journalIds(id);
		Map<String, PuzzleStateEntity> byPuzzle = statesOf(id);
		Map<PuzzleType, PuzzleHandler> available = handlersByType();
		return mission.puzzles()
			.stream()
			.map(puzzle -> view(mission, puzzle, inJournal, byPuzzle, available))
			.toList();
	}

	/**
	 * Μια απόπειρα σε γρίφο.
	 *
	 * @throws com.escapehub.common.ForbiddenException αν ο παίκτης δεν είναι μέλος της ομάδας
	 * @throws NotFoundException αν ο γρίφος δεν υπάρχει στην αποστολή
	 * @throws BadRequestException αν η απόπειρα δεν είναι έγκυρη για τον γρίφο (π.χ. άγνωστη ενέργεια)
	 * @throws ConflictException αν η αποστολή ολοκληρώθηκε, ο γρίφος είναι κλειδωμένος ή λυμένος, ή ο τύπος του
	 *     δεν υποστηρίζεται ακόμη
	 */
	public AttemptResult attempt(PlayerId player, PlaythroughId id, String puzzleId, PuzzleInput input) {
		// Δύο μέλη που κάνουν απόπειρα στον ίδιο γρίφο την ίδια στιγμή συγκρούονται στο version ή στο μοναδικό
		// κλειδί του puzzle_state. Η απόπειρα που έχασε ξαναγίνεται σε νέα συναλλαγή, με την κατάσταση που
		// άφησε η άλλη. Μετά από MAX_TRIES συγκρούσεις απαντά 409 (GlobalExceptionHandler).
		for (int tries = 1;; tries++) {
			try {
				return transactions.execute(status -> attemptOnce(player, id, puzzleId, input));
			}
			catch (OptimisticLockingFailureException | DataIntegrityViolationException ex) {
				if (tries >= MAX_TRIES) {
					throw ex;
				}
			}
		}
	}

	private AttemptResult attemptOnce(PlayerId player, PlaythroughId id, String puzzleId, PuzzleInput input) {
		PlaythroughDetails playthrough = playthroughs.details(player, id);
		if (playthrough.completedAt() != null) {
			throw new ConflictException(COMPLETED);
		}
		Mission mission = missions.get(playthrough.missionId());
		Puzzle puzzle = mission.findPuzzle(puzzleId).orElseThrow(() -> new NotFoundException(PUZZLE_NOT_FOUND));
		Map<String, PuzzleStateEntity> byPuzzle = statesOf(id);
		PuzzleStatus status = PuzzleRules.status(puzzle, journalIds(id), solvedIds(byPuzzle));
		if (status == PuzzleStatus.LOCKED) {
			throw new ConflictException(LOCKED);
		}
		if (status == PuzzleStatus.SOLVED) {
			throw new ConflictException(ALREADY_SOLVED);
		}
		Map<PuzzleType, PuzzleHandler> available = handlersByType();
		PuzzleHandler handler = available.get(puzzle.type());
		if (handler == null) {
			throw new ConflictException(UNSUPPORTED);
		}

		PuzzleStateEntity state = byPuzzle.getOrDefault(puzzleId, new PuzzleStateEntity(id.value(), puzzleId));
		AttemptOutcome outcome;
		try {
			outcome = handler.attempt(puzzle, state.getProgress(), player,
					(input != null) ? input : new PuzzleInput(null, null, Map.of()));
		}
		catch (InvalidAttemptException ex) {
			throw new BadRequestException(ex.getMessage());
		}
		Instant now = Instant.now();
		String result = outcome.result().name();
		attempts.save(new PuzzleAttemptEntity(id.value(), puzzleId, player.value(), result, now));

		boolean solved = outcome.result() == AttemptOutcome.Result.SOLVED;
		if (solved) {
			state.solve(player.value(), now);
			puzzle.reveals().forEach(evidence -> journal.record(id, evidence, player));
		}
		if (outcome.progress() != null) {
			state.updateProgress(outcome.progress());
		}
		if (solved || state.getId() != null || outcome.progress() != null) {
			// Με saveAndFlush η σύγκρουση με ταυτόχρονη απόπειρα (optimistic locking ή μοναδικό κλειδί)
			// φαίνεται εδώ και γίνεται 409 στον GlobalExceptionHandler.
			byPuzzle.put(puzzleId, states.saveAndFlush(state));
		}

		PuzzleView view = view(mission, puzzle, journalIds(id), byPuzzle, available);
		List<String> revealed = solved ? puzzle.reveals() : List.of();
		return new AttemptResult(view, outcome.result(), messageOf(outcome), revealed,
				solved && puzzle.completesMission());
	}

	private PuzzleView view(Mission mission, Puzzle puzzle, Set<String> inJournal,
			Map<String, PuzzleStateEntity> byPuzzle, Map<PuzzleType, PuzzleHandler> available) {
		PuzzleStatus status = PuzzleRules.status(puzzle, inJournal, solvedIds(byPuzzle));
		PuzzleStateEntity state = byPuzzle.get(puzzle.id());
		String pathTitle = mission.paths()
			.stream()
			.filter(path -> path.id().equals(puzzle.path()))
			.map(MissionPath::title)
			.findFirst()
			.orElse("");
		String progress = (state != null) ? state.getProgress() : null;
		PuzzleHandler handler = available.get(puzzle.type());
		List<String> described = (handler != null) ? handler.progressDescription(puzzle, progress) : List.of();
		return new PuzzleView(puzzle.id(), puzzle.title(), puzzle.prompt(), puzzle.path(), pathTitle,
				puzzle.type(), status, puzzle.actions(), puzzle.fields(),
				puzzle.contributors(), progress, puzzle.completesMission(),
				handler != null, described);
	}

	private Set<String> journalIds(PlaythroughId id) {
		return journal.entries(id).stream().map(JournalEntry::evidenceId).collect(Collectors.toSet());
	}

	private Map<String, PuzzleStateEntity> statesOf(PlaythroughId id) {
		return states.findByPlaythroughId(id.value())
			.stream()
			.collect(Collectors.toMap(PuzzleStateEntity::getPuzzleId, Function.identity()));
	}

	private static Set<String> solvedIds(Map<String, PuzzleStateEntity> byPuzzle) {
		return byPuzzle.values()
			.stream()
			.filter(PuzzleStateEntity::isSolved)
			.map(PuzzleStateEntity::getPuzzleId)
			.collect(Collectors.toSet());
	}

	private Map<PuzzleType, PuzzleHandler> handlersByType() {
		return handlers.orderedStream()
			.collect(Collectors.toMap(PuzzleHandler::type, Function.identity(), (first, second) -> first));
	}

	private static String messageOf(AttemptOutcome outcome) {
		if (outcome.message() != null && !outcome.message().isBlank()) {
			return outcome.message();
		}
		return switch (outcome.result()) {
			case SOLVED -> SOLVED_MESSAGE;
			case INCORRECT -> INCORRECT_MESSAGE;
			case PROGRESS -> PROGRESS_MESSAGE;
		};
	}

}
