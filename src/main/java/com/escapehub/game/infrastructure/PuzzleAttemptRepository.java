package com.escapehub.game.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Πρόσβαση στον πίνακα {@code puzzle_attempt}.
 */
public interface PuzzleAttemptRepository extends JpaRepository<PuzzleAttemptEntity, Long> {

	long countByPlaythroughIdAndPuzzleId(Long playthroughId, String puzzleId);

}
