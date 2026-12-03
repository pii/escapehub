package com.escapehub.game.infrastructure;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Πρόσβαση στον πίνακα {@code puzzle_state}.
 */
public interface PuzzleStateRepository extends JpaRepository<PuzzleStateEntity, Long> {

	List<PuzzleStateEntity> findByPlaythroughId(Long playthroughId);

	Optional<PuzzleStateEntity> findByPlaythroughIdAndPuzzleId(Long playthroughId, String puzzleId);

}
