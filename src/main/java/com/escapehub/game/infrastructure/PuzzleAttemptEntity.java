package com.escapehub.game.infrastructure;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Γραμμή του πίνακα {@code puzzle_attempt}: μία απόπειρα σε γρίφο.
 */
@Entity
@Table(name = "puzzle_attempt")
public class PuzzleAttemptEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "playthrough_id", nullable = false)
	private Long playthroughId;

	@Column(name = "puzzle_id", nullable = false, length = 100)
	private String puzzleId;

	@Column(name = "player_id", nullable = false)
	private Long playerId;

	@Column(nullable = false, length = 20)
	private String result;

	@Column(name = "attempted_at", nullable = false)
	private Instant attemptedAt;

	protected PuzzleAttemptEntity() {
	}

	public PuzzleAttemptEntity(long playthroughId, String puzzleId, long playerId, String result, Instant at) {
		this.playthroughId = playthroughId;
		this.puzzleId = puzzleId;
		this.playerId = playerId;
		this.result = result;
		this.attemptedAt = at;
	}

	public Long getId() {
		return id;
	}

	public Long getPlaythroughId() {
		return playthroughId;
	}

	public String getPuzzleId() {
		return puzzleId;
	}

	public Long getPlayerId() {
		return playerId;
	}

	public String getResult() {
		return result;
	}

	public Instant getAttemptedAt() {
		return attemptedAt;
	}

}
