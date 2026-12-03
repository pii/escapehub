package com.escapehub.game.infrastructure;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Γραμμή του πίνακα {@code puzzle_state}: πρόοδος ή λύση ενός γρίφου σε ένα playthrough.
 */
@Entity
@Table(name = "puzzle_state")
public class PuzzleStateEntity {

	public static final String IN_PROGRESS = "IN_PROGRESS";

	public static final String SOLVED = "SOLVED";

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "playthrough_id", nullable = false)
	private Long playthroughId;

	@Column(name = "puzzle_id", nullable = false, length = 100)
	private String puzzleId;

	@Column(nullable = false, length = 20)
	private String status;

	@Column(columnDefinition = "text")
	private String progress;

	@Column(name = "solved_by")
	private Long solvedBy;

	@Column(name = "solved_at")
	private Instant solvedAt;

	@Version
	private long version;

	protected PuzzleStateEntity() {
	}

	public PuzzleStateEntity(long playthroughId, String puzzleId) {
		this.playthroughId = playthroughId;
		this.puzzleId = puzzleId;
		this.status = IN_PROGRESS;
	}

	public void updateProgress(String progress) {
		this.progress = progress;
	}

	public void solve(long playerId, Instant at) {
		this.status = SOLVED;
		this.solvedBy = playerId;
		this.solvedAt = at;
	}

	public boolean isSolved() {
		return SOLVED.equals(status);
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

	public String getStatus() {
		return status;
	}

	public String getProgress() {
		return progress;
	}

	public Long getSolvedBy() {
		return solvedBy;
	}

	public Instant getSolvedAt() {
		return solvedAt;
	}

	public long getVersion() {
		return version;
	}

}
