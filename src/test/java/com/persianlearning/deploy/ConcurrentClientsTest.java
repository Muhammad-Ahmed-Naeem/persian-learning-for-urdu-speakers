package com.persianlearning.deploy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.persianlearning.contract.ConcurrencyConflictException;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;
import com.persianlearning.stubs.InMemoryDALFacade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
class ConcurrentClientsTest {

    @Test
    void fourClientsReadWriteAndKeepSeparateAttempts() throws Exception {
        // Arrange
        VersionedStore store = new VersionedStore();
        seedAttempt(store, "chapter-a", "opt-a", true);
        seedAttempt(store, "chapter-b", "opt-b", false);
        LearningServerHarness server = LearningServerHarness.start(store);
        ExecutorService clients = Executors.newFixedThreadPool(4);
        try {
            RemoteBusinessFacade one = server.lookup();
            RemoteBusinessFacade two = server.lookup();
            RemoteBusinessFacade three = server.lookup();
            RemoteBusinessFacade four = server.lookup();
            CyclicBarrier start = new CyclicBarrier(4);

            // Act
            List<Future<Integer>> reads = new ArrayList<Future<Integer>>();
            reads.add(clients.submit(() -> readCount(one, start)));
            reads.add(clients.submit(() -> readCount(two, start)));
            reads.add(clients.submit(() -> readCount(three, start)));
            reads.add(clients.submit(() -> readCount(four, start)));
            for (Future<Integer> read : reads) {
                assertTrue(read.get(10, TimeUnit.SECONDS) >= 2);
            }

            assertTrue(one.createChapter("باب جدا اول").isValid());
            assertTrue(two.createChapter("باب جدا دوم").isValid());
            ChapterDTO shared = find(three.getAllChapters(), "باب جدا اول");
            boolean firstRename = rename(three, shared, "باب جدا اول-تازه");
            boolean secondRename = rename(four, shared, "باب جدا اول-کهنه");

            ExerciseResultDTO resultA = one.submitExercise(answer("chapter-a", "opt-a"));
            ExerciseResultDTO resultB = two.submitExercise(answer("chapter-b", "opt-b"));

            // Assert
            assertNotEquals(firstRename, secondRename);
            assertEquals("chapter-a", resultA.getChapterId());
            assertEquals("chapter-b", resultB.getChapterId());
            assertEquals(100.0, resultA.getOverallScore(), 0.001);
            assertEquals(0.0, resultB.getOverallScore(), 0.001);
            assertEquals(1, resultA.getQuestionResults().size());
            assertEquals(1, resultB.getQuestionResults().size());
        } finally {
            clients.shutdownNow();
            server.stop();
        }
    }

    private static int readCount(RemoteBusinessFacade remote, CyclicBarrier start) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        return remote.getAllChapters().size();
    }

    private static boolean rename(RemoteBusinessFacade remote, ChapterDTO chapter, String title) throws Exception {
        try {
            return remote.renameChapter(chapter.getChapterId(), title, chapter.getVersion()).isValid();
        } catch (ConcurrencyConflictException conflict) {
            assertEquals(chapter.getVersion(), conflict.getExpectedVersion());
            return false;
        }
    }

    private static ChapterDTO find(List<ChapterDTO> chapters, String title) {
        for (ChapterDTO chapter : chapters) {
            if (title.equals(chapter.getTitle())) {
                return chapter;
            }
        }
        throw new AssertionError("Missing chapter " + title);
    }

    private static void seedAttempt(InMemoryDALFacade store, String chapterId, String optionId, boolean correct) {
        store.addChapter(new Chapter(chapterId, chapterId));
        store.saveConfiguredTypes(chapterId, Collections.singletonList(ExerciseType.MULTIPLE_CHOICE));
        Question question = new Question(chapterId + "-q", chapterId, ExerciseType.MULTIPLE_CHOICE, "سوال", 1);
        store.addQuestion(question);
        store.addOption(new McqOption(optionId, question.getQuestionId(), "گزینه", correct, 0));
        store.addOption(new McqOption(optionId + "-other", question.getQuestionId(), "دیگر", !correct, 1));
    }

    private static ExerciseSubmissionDTO answer(String chapterId, String optionId) {
        LearnerResponseDTO response = new LearnerResponseDTO(chapterId + "-q", ExerciseType.MULTIPLE_CHOICE);
        response.setSelectedOptionId(optionId);
        Map<String, LearnerResponseDTO> responses = new HashMap<String, LearnerResponseDTO>();
        responses.put(response.getQuestionId(), response);
        return new ExerciseSubmissionDTO(chapterId, responses);
    }

    private static final class VersionedStore extends InMemoryDALFacade {
        @Override
        public boolean updateChapter(Chapter chapter) {
            Chapter stored = getChapterById(chapter.getChapterId());
            int next = stored == null ? 1 : stored.getVersion() + 1;
            chapter.setVersion(next);
            return super.updateChapter(chapter);
        }
    }
}
