package com.persianlearning.client;

import com.persianlearning.business.facade.ExerciseAuthoringFacade;
import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.client.RemoteTaskRunner.Operation;
import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.awt.SecondaryLoop;
import java.awt.Toolkit;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import com.persianlearning.dto.*;
import com.persianlearning.business.validation.ValidationResult;
import java.util.List;

/** Adapts the Swing editors' model objects to the WP-02 wire contract. */
public final class RmiExerciseAuthoringFacade implements ExerciseAuthoringFacade {
    private final RemoteTaskRunner tasks;
    private final Consumer<Boolean> lock;
    private final Consumer<String> status;
    private int pending;

    public RmiExerciseAuthoringFacade(RemoteTaskRunner tasks, Consumer<Boolean> lock, Consumer<String> status) {
        this.tasks = tasks;
        this.lock = lock;
        this.status = status;
    }

    // Existing editors expect a result before they clear a draft or reload a list.
    // On the EDT, dispatch Swing events while the task runner waits for the server.
    private <T> T call(Operation<T> operation, boolean write) {
        CompletableFuture<T> reply = new CompletableFuture<>();
        Runnable start = () -> {
            if (++pending == 1) lock.accept(true);
            Consumer<Exception> failed = error -> {
                status.accept(error.getMessage());
                reply.completeExceptionally(error);
            };
            reply.whenComplete((value, error) -> {
                if (--pending == 0) lock.accept(false);
            });
            if (write) tasks.write(operation, reply::complete, failed);
            else tasks.read(operation, reply::complete, failed);
        };
        if (SwingUtilities.isEventDispatchThread()) {
            SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
            start.run();
            if (!reply.isDone()) {
                reply.whenComplete((value, error) -> loop.exit());
                loop.enter();
            }
        } else {
            SwingUtilities.invokeLater(start);
        }
        try {
            return reply.join();
        } catch (CompletionException failure) {
            Throwable cause = failure.getCause();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            throw new RemoteAccessException(cause.getMessage(), cause, write);
        }
    }

    private ValidationResult save(Operation<ValidationResult> command) {
        try {
            ValidationResult result = call(command, true);
            return result != null ? result : ValidationResult.error("server",
                    "The server did not confirm the change. Refresh before trying again.");
        } catch (com.persianlearning.contract.ConcurrencyConflictException conflict) {
            return ValidationResult.error("version", RemoteTaskRunner.failureMessage(conflict));
        } catch (RuntimeException failure) {
            return ValidationResult.error("request", RemoteTaskRunner.failureMessage(failure));
        }
    }

    @Override
    public List<GlossaryEntry> getGlossaryEntries(String chapterId) {
        return call(service -> {
            List<GlossaryEntry> entries = new ArrayList<>();
            for (GlossaryEntryDTO row : service.getGlossaryEntryDTOs(chapterId)) {
                entries.add(new GlossaryEntry(row.getEntryId(), chapterId, row.getPersianWord(), row.getUrduMeaning()));
            }
            return entries;
        }, false);
    }

    @Override
    public List<ExerciseType> getConfiguredExerciseTypes(String chapterId) {
        return call(service -> service.getConfiguredExerciseTypes(chapterId), false);
    }

    @Override
    public ValidationResult saveConfiguredExerciseTypes(String chapterId, List<ExerciseType> types) {
        return save(service -> service.saveConfiguredExerciseTypes(chapterId, types));
    }

    @Override
    public List<QuestionDTO> getMcqQuestions(String chapterId) {
        return call(service -> service.getMcqQuestions(chapterId), false);
    }

    @Override
    public List<McqOptionDTO> getMcqOptions(String questionId) {
        return call(service -> service.getMcqOptions(questionId), false);
    }

    @Override
    public ValidationResult createMcq(String chapterId, String prompt, List<McqOption> options) {
        return save(service -> service.createMcq(chapterId, prompt, optionDTOs(options)));
    }

    @Override
    public ValidationResult updateMcq(String questionId, String prompt, List<McqOption> options) {
        return save(service -> service.updateMcq(questionId, prompt, optionDTOs(options)));
    }

    @Override
    public String getMcqDeleteWarning(String questionId) {
        return call(service -> service.getMcqDeleteWarning(questionId), false);
    }

    @Override
    public ValidationResult deleteMcq(String questionId, boolean confirmed) {
        return save(service -> service.deleteMcq(questionId, confirmed));
    }

    @Override
    public ValidationResult reorderMcq(String chapterId, String questionId, boolean moveUp) {
        return save(service -> service.reorderMcq(chapterId, questionId, moveUp));
    }

    @Override
    public List<QuestionDTO> getMatchingQuestions(String chapterId) {
        return call(service -> service.getMatchingQuestions(chapterId), false);
    }

    @Override
    public VocabularyMatchingQuestion getMatchingQuestion(String questionId) {
        return call(service -> {
            QuestionDTO row = service.getMatchingQuestionDTO(questionId);
            if (row == null) return null;
            VocabularyMatchingQuestion question = new VocabularyMatchingQuestion(questionId, row.getChapterId(), row.getPrompt(),
                    row.getDisplayOrder());
            for (MatchingPairDTO item : service.getMatchingPairs(questionId)) {
                question.getPairs().add(pair(item, questionId));
            }
            return question;
        }, false);
    }

    @Override
    public ValidationResult createMatchingQuestion(String chapterId, String prompt, List<MatchingPair> pairs) {
        return save(service -> service.createMatchingQuestion(chapterId, prompt, pairDTOs(pairs)));
    }

    @Override
    public ValidationResult updateMatchingQuestion(String questionId, String prompt, List<MatchingPair> pairs) {
        return save(service -> service.updateMatchingQuestion(questionId, prompt, pairDTOs(pairs)));
    }

    @Override
    public String getMatchingDeleteWarning(String questionId) {
        return call(service -> service.getMatchingDeleteWarning(questionId), false);
    }

    @Override
    public ValidationResult deleteMatchingQuestion(String questionId, boolean confirmed) {
        return save(service -> service.deleteMatchingQuestion(questionId, confirmed));
    }

    @Override
    public ValidationResult reorderMatchingQuestion(String chapterId, String questionId, boolean moveUp) {
        return save(service -> service.reorderMatchingQuestion(chapterId, questionId, moveUp));
    }

    @Override
    public MatchingPair pairFromGlossary(String chapterId, String entryId) {
        MatchingPair result = call(service -> pair(service.pairFromGlossary(chapterId, entryId), null), false);
        result.setGlossaryEntryId(entryId);
        return result;
    }

    @Override
    public List<QuestionDTO> getSentenceCompletionQuestions(String chapterId) {
        return call(service -> service.getSentenceCompletionQuestions(chapterId), false);
    }

    @Override
    public SentenceCompletionQuestion getSentenceCompletionQuestion(String questionId) {
        return call(service -> {
            QuestionDTO row = service.getSentenceCompletionQuestionDTO(questionId);
            if (row == null) return null;
            SentenceCompletionQuestion question = new SentenceCompletionQuestion(questionId, row.getChapterId(), row.getPrompt(),
                    row.getDisplayOrder(), row.getIncompleteSentence(), row.getModelAnswer());
            for (AlternativeAnswerDTO item : service.getSentenceCompletionAlternatives(questionId)) {
                question.getAlternatives().add(new AlternativeCompletion(item.getAltId(), questionId,
                        item.getAlternativeText(), item.getOrderIndex()));
            }
            return question;
        }, false);
    }

    @Override
    public ValidationResult createSentenceCompletion(String chapterId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) {
        List<AlternativeAnswerDTO> answers = new ArrayList<>();
        for (AlternativeCompletion item : alternatives) {
            answers.add(new AlternativeAnswerDTO(item.getAltId(), item.getAlternativeText(), item.getOrderIndex()));
        }
        return save(service -> service.createSentenceCompletion(chapterId, prompt, sentence, modelCompletion, answers));
    }

    @Override
    public ValidationResult updateSentenceCompletion(String questionId, String prompt, String sentence, String modelCompletion, List<AlternativeCompletion> alternatives) {
        List<AlternativeAnswerDTO> answers = new ArrayList<>();
        for (AlternativeCompletion item : alternatives) {
            answers.add(new AlternativeAnswerDTO(item.getAltId(), item.getAlternativeText(), item.getOrderIndex()));
        }
        return save(service -> service.updateSentenceCompletion(questionId, prompt, sentence, modelCompletion, answers));
    }

    @Override
    public String getSentenceCompletionDeleteWarning(String questionId) {
        return call(service -> service.getSentenceCompletionDeleteWarning(questionId), false);
    }

    @Override
    public ValidationResult deleteSentenceCompletion(String questionId, boolean confirmed) {
        return save(service -> service.deleteSentenceCompletion(questionId, confirmed));
    }

    @Override
    public ValidationResult moveSentenceCompletionQuestion(String chapterId, String questionId, int direction) {
        return save(service -> service.moveSentenceCompletionQuestion(chapterId, questionId, direction));
    }

    @Override
    public List<QuestionDTO> getTranslationQuestions(String chapterId) {
        return call(service -> service.getTranslationQuestions(chapterId), false);
    }

    @Override
    public TranslationQuestion getTranslationQuestion(String questionId) {
        return call(service -> {
            QuestionDTO row = service.getTranslationQuestionDTO(questionId);
            if (row == null) return null;
            TranslationQuestion question = new TranslationQuestion(questionId, row.getChapterId(), row.getPrompt(),
                    row.getDisplayOrder(), row.getSourceText(), row.getModelAnswer());
            for (AlternativeAnswerDTO item : service.getTranslationAlternatives(questionId)) {
                question.getAlternatives().add(new AlternativeTranslation(item.getAltId(), questionId,
                        item.getAlternativeText(), item.getOrderIndex()));
            }
            return question;
        }, false);
    }

    @Override
    public ValidationResult createTranslationQuestion(String chapterId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        List<AlternativeAnswerDTO> answers = new ArrayList<>();
        for (AlternativeTranslation item : alternatives) {
            answers.add(new AlternativeAnswerDTO(item.getAltId(), item.getAlternativeText(), item.getOrderIndex()));
        }
        return save(service -> service.createTranslationQuestion(chapterId, prompt, sourceText, modelTranslation, answers));
    }

    @Override
    public ValidationResult updateTranslationQuestion(String questionId, String prompt, String sourceText, String modelTranslation, List<AlternativeTranslation> alternatives) {
        List<AlternativeAnswerDTO> answers = new ArrayList<>();
        for (AlternativeTranslation item : alternatives) {
            answers.add(new AlternativeAnswerDTO(item.getAltId(), item.getAlternativeText(), item.getOrderIndex()));
        }
        return save(service -> service.updateTranslationQuestion(questionId, prompt, sourceText, modelTranslation, answers));
    }

    @Override
    public String getTranslationDeleteWarning(String questionId) {
        return call(service -> service.getTranslationDeleteWarning(questionId), false);
    }

    @Override
    public ValidationResult deleteTranslationQuestion(String questionId, boolean confirmed) {
        return save(service -> service.deleteTranslationQuestion(questionId, confirmed));
    }

    @Override
    public boolean moveTranslationQuestionUp(String chapterId, String questionId) {
        return call(service -> service.moveTranslationQuestionUp(chapterId, questionId), true);
    }

    @Override
    public boolean moveTranslationQuestionDown(String chapterId, String questionId) {
        return call(service -> service.moveTranslationQuestionDown(chapterId, questionId), true);
    }

    @Override
    public List<QuestionDTO> getPersianTypingQuestions(String chapterId) {
        return call(service -> service.getPersianTypingQuestions(chapterId), false);
    }

    @Override
    public PersianTypingQuestion getPersianTypingQuestion(String questionId) {
        return call(service -> {
            QuestionDTO row = service.getPersianTypingQuestionDTO(questionId);
            if (row == null) return null;
            PersianTypingQuestion question = new PersianTypingQuestion(questionId, row.getChapterId(), row.getPrompt(),
                    row.getDisplayOrder(), row.getModelAnswer());
            for (AlternativeAnswerDTO item : service.getPersianTypingAlternatives(questionId)) {
                question.getAlternatives().add(new AlternativePersianTyping(item.getAltId(), questionId,
                        item.getAlternativeText(), item.getOrderIndex()));
            }
            return question;
        }, false);
    }

    @Override
    public ValidationResult createPersianTypingQuestion(String chapterId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        List<AlternativeAnswerDTO> answers = new ArrayList<>();
        for (AlternativePersianTyping item : alternatives) {
            answers.add(new AlternativeAnswerDTO(item.getAltId(), item.getAlternativeText(), item.getOrderIndex()));
        }
        return save(service -> service.createPersianTypingQuestion(chapterId, prompt, modelAnswer, answers));
    }

    @Override
    public ValidationResult updatePersianTypingQuestion(String questionId, String prompt, String modelAnswer, List<AlternativePersianTyping> alternatives) {
        List<AlternativeAnswerDTO> answers = new ArrayList<>();
        for (AlternativePersianTyping item : alternatives) {
            answers.add(new AlternativeAnswerDTO(item.getAltId(), item.getAlternativeText(), item.getOrderIndex()));
        }
        return save(service -> service.updatePersianTypingQuestion(questionId, prompt, modelAnswer, answers));
    }

    @Override
    public String getPersianTypingDeleteWarning(String questionId) {
        return call(service -> service.getPersianTypingDeleteWarning(questionId), false);
    }

    @Override
    public ValidationResult deletePersianTypingQuestion(String questionId, boolean confirmed) {
        return save(service -> service.deletePersianTypingQuestion(questionId, confirmed));
    }

    @Override
    public boolean movePersianTypingQuestionUp(String chapterId, String questionId) {
        return call(service -> service.movePersianTypingQuestionUp(chapterId, questionId), true);
    }

    @Override
    public boolean movePersianTypingQuestionDown(String chapterId, String questionId) {
        return call(service -> service.movePersianTypingQuestionDown(chapterId, questionId), true);
    }

    private static List<McqOptionDTO> optionDTOs(List<McqOption> options) {
        List<McqOptionDTO> rows = new ArrayList<>();
        for (McqOption item : options) {
            rows.add(new McqOptionDTO(item.getOptionId(), item.getOptionText(), item.isCorrect(), item.getOrderIndex()));
        }
        return rows;
    }

    private static List<MatchingPairDTO> pairDTOs(List<MatchingPair> pairs) {
        List<MatchingPairDTO> rows = new ArrayList<>();
        for (MatchingPair item : pairs) {
            rows.add(new MatchingPairDTO(item.getPairId(), item.getLeftItem(), item.getRightItem(), item.getOrderIndex()));
        }
        return rows;
    }

    private static MatchingPair pair(MatchingPairDTO item, String questionId) {
        return new MatchingPair(item.getPairId(), questionId, item.getLeftItem(), item.getRightItem(), item.getOrderIndex());
    }
}
