package com.escapehub.game.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.escapehub.common.NotFoundException;
import com.escapehub.game.PlaythroughId;
import com.escapehub.game.application.AttemptResult;
import com.escapehub.game.application.PuzzleService;
import com.escapehub.game.application.PuzzleView;
import com.escapehub.game.domain.PuzzleInput;
import com.escapehub.mission.domain.PuzzleAction;
import com.escapehub.mission.domain.PuzzleField;
import com.escapehub.user.CurrentPlayer;
import com.escapehub.user.PlayerId;

/**
 * REST API για τους γρίφους ενός playthrough (US-10). Τα σφάλματα επιστρέφονται ως {@code ProblemDetail}:
 * 403 για όσους δεν είναι μέλη, 404 για άγνωστο γρίφο, 409 για κλειδωμένο ή λυμένο γρίφο.
 */
@RestController
@RequestMapping("/api/playthroughs/{id}/puzzles")
class PuzzleApiController {

	private final PuzzleService puzzles;

	PuzzleApiController(PuzzleService puzzles) {
		this.puzzles = puzzles;
	}

	@GetMapping
	List<PuzzleResponse> puzzles(@CurrentPlayer PlayerId player, @PathVariable long id) {
		return puzzles.puzzles(player, playthrough(id)).stream().map(PuzzleResponse::of).toList();
	}

	@PostMapping("/{puzzleId}/attempts")
	AttemptResponse attempt(@CurrentPlayer PlayerId player, @PathVariable long id, @PathVariable String puzzleId,
			@RequestBody(required = false) AttemptRequest body) {
		PuzzleInput input = (body != null) ? new PuzzleInput(body.answer(), body.action(), body.fields())
				: new PuzzleInput(null, null, Map.of());
		return AttemptResponse.of(puzzles.attempt(player, playthrough(id), puzzleId, input));
	}

	private static PlaythroughId playthrough(long id) {
		if (id <= 0) {
			throw new NotFoundException("Το παιχνίδι δεν βρέθηκε.");
		}
		return new PlaythroughId(id);
	}

	record AttemptRequest(String answer, String action, Map<String, String> fields) {
	}

	record PuzzleResponse(String id, String title, String prompt, String path, String type, String status,
			List<PuzzleAction> actions, List<PuzzleField> fields, Integer contributors, String progress,
			boolean completesMission, boolean supported, List<String> progressDescription) {

		static PuzzleResponse of(PuzzleView puzzle) {
			return new PuzzleResponse(puzzle.id(), puzzle.title(), puzzle.prompt(), puzzle.path(),
					puzzle.type().name(), puzzle.status().name(), puzzle.actions(), puzzle.fields(),
					puzzle.contributors(), puzzle.progress(), puzzle.completesMission(),
					puzzle.supported(), puzzle.progressDescription());
		}

	}

	record AttemptResponse(String result, String message, List<String> revealed, boolean completesMission,
			PuzzleResponse puzzle) {

		static AttemptResponse of(AttemptResult result) {
			return new AttemptResponse(result.result().name(), result.message(), result.revealed(),
					result.completesMission(), PuzzleResponse.of(result.puzzle()));
		}

	}

}
