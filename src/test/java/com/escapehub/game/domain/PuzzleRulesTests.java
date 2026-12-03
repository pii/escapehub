package com.escapehub.game.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.escapehub.mission.domain.Answer;
import com.escapehub.mission.domain.Puzzle;
import com.escapehub.mission.domain.PuzzleType;

class PuzzleRulesTests {

	private static final Puzzle FINAL = puzzle("archive-1816", List.of("meeting-place", "sitter", "book-identity"));

	private static final Puzzle FIRST = puzzle("restore-letter", List.of("sealed-letter"));

	private static final Puzzle ALWAYS_OPEN = puzzle("free", List.of());

	@Test
	void puzzleIsLockedWhileEvidenceIsMissing() {
		assertThat(PuzzleRules.status(FIRST, Set.of(), Set.of())).isEqualTo(PuzzleStatus.LOCKED);
		assertThat(PuzzleRules.status(FINAL, Set.of("meeting-place", "sitter"), Set.of()))
			.isEqualTo(PuzzleStatus.LOCKED);
	}

	@Test
	void puzzleOpensWhenAllUnlockingEvidenceIsInJournal() {
		assertThat(PuzzleRules.status(FIRST, Set.of("sealed-letter"), Set.of())).isEqualTo(PuzzleStatus.OPEN);
		assertThat(PuzzleRules.status(FINAL, Set.of("book-identity", "sitter", "meeting-place", "extra"),
				Set.of()))
			.isEqualTo(PuzzleStatus.OPEN);
	}

	@Test
	void puzzleWithoutRequirementsIsOpenFromTheStart() {
		assertThat(PuzzleRules.status(ALWAYS_OPEN, Set.of(), Set.of())).isEqualTo(PuzzleStatus.OPEN);
	}

	@Test
	void solvedPuzzleStaysSolvedRegardlessOfJournal() {
		assertThat(PuzzleRules.status(FIRST, Set.of(), Set.of("restore-letter")))
			.isEqualTo(PuzzleStatus.SOLVED);
		assertThat(PuzzleRules.status(FIRST, Set.of("sealed-letter"), Set.of("other")))
			.isEqualTo(PuzzleStatus.OPEN);
	}

	private static Puzzle puzzle(String id, List<String> unlockedBy) {
		Answer answer = new Answer(List.of("x"), List.of(), List.of(), null);
		return new Puzzle(id, "letter", PuzzleType.TEXT_ANSWER, "Τίτλος", null, unlockedBy,
				List.of(), List.of(), null, List.of(), null, answer, false);
	}

}
