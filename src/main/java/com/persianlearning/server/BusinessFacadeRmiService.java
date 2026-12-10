package com.persianlearning.server;

import com.persianlearning.contract.TeacherEndpoint;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.persianlearning.business.exception.BusinessException;
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.contract.ContractVersion;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.contract.RemoteServiceException;
import com.persianlearning.dal.dao.mysql.TransactionManager;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.AlternativeAnswerDTO;
import com.persianlearning.dto.AlternativeCompletion;
import com.persianlearning.dto.AlternativePersianTyping;
import com.persianlearning.dto.AlternativeTranslation;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterComponent;
import com.persianlearning.dto.ChapterComponentDTO;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ComponentType;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.GlossaryEntry;
import com.persianlearning.dto.GlossaryEntryDTO;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.MatchingPairDTO;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.McqOptionDTO;
import com.persianlearning.dto.QuestionDTO;

// WP-02: Server-side RMI adapter (Server Adapter in 2-Tier RMI Chain)
// Exports IBusinessFacade over Java RMI, enforces transactions on writes, and sanitizes internal errors.
public class BusinessFacadeRmiService extends UnicastRemoteObject implements RemoteBusinessFacade {

    private static final long serialVersionUID = 1L;
    private static final Logger LOGGER = Logger.getLogger(BusinessFacadeRmiService.class.getName());

    private final transient IBusinessFacade delegate;
    private final transient boolean useTransactions;

    public BusinessFacadeRmiService(IBusinessFacade delegate) throws RemoteException {
        this(delegate, 0, true);
    }

    public BusinessFacadeRmiService(IBusinessFacade delegate, int servicePort) throws RemoteException {
        this(delegate, servicePort, true);
    }

    public BusinessFacadeRmiService(IBusinessFacade delegate, int servicePort, boolean useTransactions) throws RemoteException {
        this(delegate, servicePort, useTransactions, null);
    }

    BusinessFacadeRmiService(IBusinessFacade delegate, int servicePort, boolean useTransactions,
                             TeacherEndpoint sockets) throws RemoteException {
        super(servicePort, sockets, sockets);
        if (delegate == null) {
            throw new IllegalArgumentException("IBusinessFacade delegate cannot be null.");
        }
        this.delegate = delegate;
        this.useTransactions = useTransactions;
    }

    @Override
    public String getContractVersion() throws RemoteException {
        return executeRead("getContractVersion", new Operation<String>() {
            @Override
            public String run() {
                String version = delegate.getContractVersion();
                return (version != null) ? version : ContractVersion.CURRENT;
            }
        });
    }

    // --- UC-01: Chapter Management ---

    @Override
    public ValidationResult createChapter(final String title) throws RemoteException {
        return executeWriteValidation("createChapter", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.createChapter(title);
            }
        });
    }

    @Override
    public List<ChapterDTO> getAllChapters() throws RemoteException {
        return executeRead("getAllChapters", new Operation<List<ChapterDTO>>() {
            @Override
            public List<ChapterDTO> run() {
                return delegate.getAllChapters();
            }
        });
    }

    @Override
    public ChapterDTO getChapter(final String id) throws RemoteException {
        return executeRead("getChapter", new Operation<ChapterDTO>() {
            @Override
            public ChapterDTO run() {
                return delegate.getChapter(id);
            }
        });
    }

    @Override
    public ValidationResult renameChapter(final String id, final String title, final int expectedVersion) throws RemoteException {
        return executeWriteValidation("renameChapter", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.renameChapter(id, title, expectedVersion);
            }
        });
    }

    @Override
    public String getDeleteWarning(final String id) throws RemoteException {
        return executeRead("getDeleteWarning", new Operation<String>() {
            @Override
            public String run() {
                return delegate.getDeleteWarning(id);
            }
        });
    }

    @Override
    public ValidationResult deleteChapter(final String id, final boolean confirmed) throws RemoteException {
        return executeWriteValidation("deleteChapter", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.deleteChapter(id, confirmed);
            }
        });
    }

    // --- UC-02: Chapter Structure ---

    @Override
    public List<ComponentType> getSupportedComponents() throws RemoteException {
        return executeRead("getSupportedComponents", new Operation<List<ComponentType>>() {
            @Override
            public List<ComponentType> run() {
                return delegate.getSupportedComponents();
            }
        });
    }

    @Override
    public List<ChapterComponentDTO> getStructureDTO(final String chapterId) throws RemoteException {
        return executeRead("getStructureDTO", new Operation<List<ChapterComponentDTO>>() {
            @Override
            public List<ChapterComponentDTO> run() {
                return delegate.getStructureDTO(chapterId);
            }
        });
    }

    @Override
    public ValidationResult configureStructure(final String chapterId, final List<ComponentType> types) throws RemoteException {
        return executeWriteValidation("configureStructure", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.configureStructure(chapterId, types);
            }
        });
    }

    // --- UC-03: Instructional Content ---

    @Override
    public List<ChapterComponentDTO> getConfiguredComponentDTOs(final String chapterId) throws RemoteException {
        return executeRead("getConfiguredComponentDTOs", new Operation<List<ChapterComponentDTO>>() {
            @Override
            public List<ChapterComponentDTO> run() {
                return delegate.getConfiguredComponentDTOs(chapterId);
            }
        });
    }

    @Override
    public ValidationResult saveContent(final String componentId, final String content) throws RemoteException {
        return executeWriteValidation("saveContent", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.saveContent(componentId, content);
            }
        });
    }

    @Override
    public ValidationResult removeContent(final String componentId) throws RemoteException {
        return executeWriteValidation("removeContent", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.removeContent(componentId);
            }
        });
    }

    @Override
    public boolean isChapterComplete(final String chapterId) throws RemoteException {
        return executeRead("isChapterComplete", new Operation<Boolean>() {
            @Override
            public Boolean run() {
                return delegate.isChapterComplete(chapterId);
            }
        });
    }

    // --- UC-04: Glossary Management ---

    @Override
    public List<ChapterDTO> getGlossaryChapters() throws RemoteException {
        return executeRead("getGlossaryChapters", new Operation<List<ChapterDTO>>() {
            @Override
            public List<ChapterDTO> run() {
                return toChapterDTOs(delegate.getGlossaryChapters());
            }
        });
    }

    @Override
    public ValidationResult addGlossaryEntry(final String chapterId, final String persian, final String urdu) throws RemoteException {
        return executeWriteValidation("addGlossaryEntry", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.addGlossaryEntry(chapterId, persian, urdu);
            }
        });
    }

    @Override
    public List<GlossaryEntryDTO> getGlossaryEntryDTOs(final String chapterId) throws RemoteException {
        return executeRead("getGlossaryEntryDTOs", new Operation<List<GlossaryEntryDTO>>() {
            @Override
            public List<GlossaryEntryDTO> run() {
                return delegate.getGlossaryEntryDTOs(chapterId);
            }
        });
    }

    @Override
    public GlossaryEntryDTO getGlossaryEntryDTO(final String entryId) throws RemoteException {
        return executeRead("getGlossaryEntryDTO", new Operation<GlossaryEntryDTO>() {
            @Override
            public GlossaryEntryDTO run() {
                return delegate.getGlossaryEntryDTO(entryId);
            }
        });
    }

    @Override
    public ValidationResult updateGlossaryEntry(final String entryId, final String persian, final String urdu) throws RemoteException {
        return executeWriteValidation("updateGlossaryEntry", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.updateGlossaryEntry(entryId, persian, urdu);
            }
        });
    }

    @Override
    public String getGlossaryDeleteWarning(final String entryId) throws RemoteException {
        return executeRead("getGlossaryDeleteWarning", new Operation<String>() {
            @Override
            public String run() {
                return delegate.getGlossaryDeleteWarning(entryId);
            }
        });
    }

    @Override
    public ValidationResult deleteGlossaryEntry(final String entryId, final boolean confirmed) throws RemoteException {
        return executeWriteValidation("deleteGlossaryEntry", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.deleteGlossaryEntry(entryId, confirmed);
            }
        });
    }

    // --- Chapter Exercise Configuration ---

    @Override
    public List<ExerciseType> getSupportedExerciseTypes() throws RemoteException {
        return executeRead("getSupportedExerciseTypes", new Operation<List<ExerciseType>>() {
            @Override
            public List<ExerciseType> run() {
                return delegate.getSupportedExerciseTypes();
            }
        });
    }

    @Override
    public List<ExerciseType> getConfiguredExerciseTypes(final String chapterId) throws RemoteException {
        return executeRead("getConfiguredExerciseTypes", new Operation<List<ExerciseType>>() {
            @Override
            public List<ExerciseType> run() {
                return delegate.getConfiguredExerciseTypes(chapterId);
            }
        });
    }

    @Override
    public ValidationResult saveConfiguredExerciseTypes(final String chapterId, final List<ExerciseType> types) throws RemoteException {
        return executeWriteValidation("saveConfiguredExerciseTypes", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.saveConfiguredExerciseTypes(chapterId, types);
            }
        });
    }

    // --- UC-05: Multiple Choice Questions ---

    @Override
    public List<QuestionDTO> getMcqQuestions(final String chapterId) throws RemoteException {
        return executeRead("getMcqQuestions", new Operation<List<QuestionDTO>>() {
            @Override
            public List<QuestionDTO> run() {
                return delegate.getMcqQuestions(chapterId);
            }
        });
    }

    @Override
    public QuestionDTO getMcqQuestionDTO(final String questionId) throws RemoteException {
        return executeRead("getMcqQuestionDTO", new Operation<QuestionDTO>() {
            @Override
            public QuestionDTO run() {
                return toQuestionDTO(delegate.getMcqQuestion(questionId));
            }
        });
    }

    @Override
    public List<McqOptionDTO> getMcqOptions(final String questionId) throws RemoteException {
        return executeRead("getMcqOptions", new Operation<List<McqOptionDTO>>() {
            @Override
            public List<McqOptionDTO> run() {
                return delegate.getMcqOptions(questionId);
            }
        });
    }

    @Override
    public ValidationResult createMcq(final String chapterId, final String prompt, final List<McqOptionDTO> options) throws RemoteException {
        return executeWriteValidation("createMcq", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.createMcq(chapterId, prompt, toMcqOptions(options));
            }
        });
    }

    @Override
    public ValidationResult updateMcq(final String questionId, final String prompt, final List<McqOptionDTO> options) throws RemoteException {
        return executeWriteValidation("updateMcq", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.updateMcq(questionId, prompt, toMcqOptions(options));
            }
        });
    }

    @Override
    public String getMcqDeleteWarning(final String questionId) throws RemoteException {
        return executeRead("getMcqDeleteWarning", new Operation<String>() {
            @Override
            public String run() {
                return delegate.getMcqDeleteWarning(questionId);
            }
        });
    }

    @Override
    public ValidationResult deleteMcq(final String questionId, final boolean confirmed) throws RemoteException {
        return executeWriteValidation("deleteMcq", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.deleteMcq(questionId, confirmed);
            }
        });
    }

    @Override
    public ValidationResult reorderMcq(final String chapterId, final String questionId, final boolean moveUp) throws RemoteException {
        return executeWriteValidation("reorderMcq", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.reorderMcq(chapterId, questionId, moveUp);
            }
        });
    }

    // --- UC-06: Vocabulary Matching Questions ---

    @Override
    public List<QuestionDTO> getMatchingQuestions(final String chapterId) throws RemoteException {
        return executeRead("getMatchingQuestions", new Operation<List<QuestionDTO>>() {
            @Override
            public List<QuestionDTO> run() {
                return delegate.getMatchingQuestions(chapterId);
            }
        });
    }

    @Override
    public QuestionDTO getMatchingQuestionDTO(final String questionId) throws RemoteException {
        return executeRead("getMatchingQuestionDTO", new Operation<QuestionDTO>() {
            @Override
            public QuestionDTO run() {
                return toQuestionDTO(delegate.getMatchingQuestion(questionId));
            }
        });
    }

    @Override
    public List<MatchingPairDTO> getMatchingPairs(final String questionId) throws RemoteException {
        return executeRead("getMatchingPairs", new Operation<List<MatchingPairDTO>>() {
            @Override
            public List<MatchingPairDTO> run() {
                return delegate.getMatchingPairs(questionId);
            }
        });
    }

    @Override
    public ValidationResult createMatchingQuestion(final String chapterId, final String prompt, final List<MatchingPairDTO> pairs) throws RemoteException {
        return executeWriteValidation("createMatchingQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.createMatchingQuestion(chapterId, prompt, toMatchingPairs(pairs));
            }
        });
    }

    @Override
    public ValidationResult updateMatchingQuestion(final String questionId, final String prompt, final List<MatchingPairDTO> pairs) throws RemoteException {
        return executeWriteValidation("updateMatchingQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.updateMatchingQuestion(questionId, prompt, toMatchingPairs(pairs));
            }
        });
    }

    @Override
    public String getMatchingDeleteWarning(final String questionId) throws RemoteException {
        return executeRead("getMatchingDeleteWarning", new Operation<String>() {
            @Override
            public String run() {
                return delegate.getMatchingDeleteWarning(questionId);
            }
        });
    }

    @Override
    public ValidationResult deleteMatchingQuestion(final String questionId, final boolean confirmed) throws RemoteException {
        return executeWriteValidation("deleteMatchingQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.deleteMatchingQuestion(questionId, confirmed);
            }
        });
    }

    @Override
    public ValidationResult reorderMatchingQuestion(final String chapterId, final String questionId, final boolean moveUp) throws RemoteException {
        return executeWriteValidation("reorderMatchingQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.reorderMatchingQuestion(chapterId, questionId, moveUp);
            }
        });
    }

    @Override
    public MatchingPairDTO pairFromGlossary(final String chapterId, final String entryId) throws RemoteException {
        return executeRead("pairFromGlossary", new Operation<MatchingPairDTO>() {
            @Override
            public MatchingPairDTO run() {
                MatchingPair pair = delegate.pairFromGlossary(chapterId, entryId);
                if (pair == null) {
                    return null;
                }
                return new MatchingPairDTO(pair.getPairId(), pair.getLeftItem(), pair.getRightItem(), pair.getOrderIndex());
            }
        });
    }

    // --- UC-07: Sentence Completion Questions ---

    @Override
    public List<QuestionDTO> getSentenceCompletionQuestions(final String chapterId) throws RemoteException {
        return executeRead("getSentenceCompletionQuestions", new Operation<List<QuestionDTO>>() {
            @Override
            public List<QuestionDTO> run() {
                return delegate.getSentenceCompletionQuestions(chapterId);
            }
        });
    }

    @Override
    public QuestionDTO getSentenceCompletionQuestionDTO(final String questionId) throws RemoteException {
        return executeRead("getSentenceCompletionQuestionDTO", new Operation<QuestionDTO>() {
            @Override
            public QuestionDTO run() {
                return toQuestionDTO(delegate.getSentenceCompletionQuestion(questionId));
            }
        });
    }

    @Override
    public List<AlternativeAnswerDTO> getSentenceCompletionAlternatives(final String questionId) throws RemoteException {
        return executeRead("getSentenceCompletionAlternatives", new Operation<List<AlternativeAnswerDTO>>() {
            @Override
            public List<AlternativeAnswerDTO> run() {
                return delegate.getSentenceCompletionAlternatives(questionId);
            }
        });
    }

    @Override
    public ValidationResult createSentenceCompletion(final String chapterId, final String prompt, final String sentence,
                                                     final String modelCompletion, final List<AlternativeAnswerDTO> alternatives) throws RemoteException {
        return executeWriteValidation("createSentenceCompletion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.createSentenceCompletion(chapterId, prompt, sentence, modelCompletion, toCompletionAlternatives(alternatives));
            }
        });
    }

    @Override
    public ValidationResult updateSentenceCompletion(final String questionId, final String prompt, final String sentence,
                                                     final String modelCompletion, final List<AlternativeAnswerDTO> alternatives) throws RemoteException {
        return executeWriteValidation("updateSentenceCompletion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.updateSentenceCompletion(questionId, prompt, sentence, modelCompletion, toCompletionAlternatives(alternatives));
            }
        });
    }

    @Override
    public String getSentenceCompletionDeleteWarning(final String questionId) throws RemoteException {
        return executeRead("getSentenceCompletionDeleteWarning", new Operation<String>() {
            @Override
            public String run() {
                return delegate.getSentenceCompletionDeleteWarning(questionId);
            }
        });
    }

    @Override
    public ValidationResult deleteSentenceCompletion(final String questionId, final boolean confirmed) throws RemoteException {
        return executeWriteValidation("deleteSentenceCompletion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.deleteSentenceCompletion(questionId, confirmed);
            }
        });
    }

    @Override
    public ValidationResult moveSentenceCompletionQuestion(final String chapterId, final String questionId, final int direction) throws RemoteException {
        return executeWriteValidation("moveSentenceCompletionQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.moveSentenceCompletionQuestion(chapterId, questionId, direction);
            }
        });
    }

    // --- UC-08: Translation Questions ---

    @Override
    public List<QuestionDTO> getTranslationQuestions(final String chapterId) throws RemoteException {
        return executeRead("getTranslationQuestions", new Operation<List<QuestionDTO>>() {
            @Override
            public List<QuestionDTO> run() {
                return delegate.getTranslationQuestions(chapterId);
            }
        });
    }

    @Override
    public QuestionDTO getTranslationQuestionDTO(final String questionId) throws RemoteException {
        return executeRead("getTranslationQuestionDTO", new Operation<QuestionDTO>() {
            @Override
            public QuestionDTO run() {
                return toQuestionDTO(delegate.getTranslationQuestion(questionId));
            }
        });
    }

    @Override
    public List<AlternativeAnswerDTO> getTranslationAlternatives(final String questionId) throws RemoteException {
        return executeRead("getTranslationAlternatives", new Operation<List<AlternativeAnswerDTO>>() {
            @Override
            public List<AlternativeAnswerDTO> run() {
                return delegate.getTranslationAlternatives(questionId);
            }
        });
    }

    @Override
    public ValidationResult createTranslationQuestion(final String chapterId, final String prompt, final String sourceText,
                                                        final String modelTranslation, final List<AlternativeAnswerDTO> alternatives) throws RemoteException {
        return executeWriteValidation("createTranslationQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.createTranslationQuestion(chapterId, prompt, sourceText, modelTranslation, toTranslationAlternatives(alternatives));
            }
        });
    }

    @Override
    public ValidationResult updateTranslationQuestion(final String questionId, final String prompt, final String sourceText,
                                                        final String modelTranslation, final List<AlternativeAnswerDTO> alternatives) throws RemoteException {
        return executeWriteValidation("updateTranslationQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.updateTranslationQuestion(questionId, prompt, sourceText, modelTranslation, toTranslationAlternatives(alternatives));
            }
        });
    }

    @Override
    public String getTranslationDeleteWarning(final String questionId) throws RemoteException {
        return executeRead("getTranslationDeleteWarning", new Operation<String>() {
            @Override
            public String run() {
                return delegate.getTranslationDeleteWarning(questionId);
            }
        });
    }

    @Override
    public ValidationResult deleteTranslationQuestion(final String questionId, final boolean confirmed) throws RemoteException {
        return executeWriteValidation("deleteTranslationQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.deleteTranslationQuestion(questionId, confirmed);
            }
        });
    }

    @Override
    public boolean moveTranslationQuestionUp(final String chapterId, final String questionId) throws RemoteException {
        return executeWrite("moveTranslationQuestionUp", new Operation<Boolean>() {
            @Override
            public Boolean run() {
                return delegate.moveTranslationQuestionUp(chapterId, questionId);
            }
        });
    }

    @Override
    public boolean moveTranslationQuestionDown(final String chapterId, final String questionId) throws RemoteException {
        return executeWrite("moveTranslationQuestionDown", new Operation<Boolean>() {
            @Override
            public Boolean run() {
                return delegate.moveTranslationQuestionDown(chapterId, questionId);
            }
        });
    }

    // --- UC-09: Persian-Typing Questions ---

    @Override
    public List<QuestionDTO> getPersianTypingQuestions(final String chapterId) throws RemoteException {
        return executeRead("getPersianTypingQuestions", new Operation<List<QuestionDTO>>() {
            @Override
            public List<QuestionDTO> run() {
                return delegate.getPersianTypingQuestions(chapterId);
            }
        });
    }

    @Override
    public QuestionDTO getPersianTypingQuestionDTO(final String questionId) throws RemoteException {
        return executeRead("getPersianTypingQuestionDTO", new Operation<QuestionDTO>() {
            @Override
            public QuestionDTO run() {
                return toQuestionDTO(delegate.getPersianTypingQuestion(questionId));
            }
        });
    }

    @Override
    public List<AlternativeAnswerDTO> getPersianTypingAlternatives(final String questionId) throws RemoteException {
        return executeRead("getPersianTypingAlternatives", new Operation<List<AlternativeAnswerDTO>>() {
            @Override
            public List<AlternativeAnswerDTO> run() {
                return delegate.getPersianTypingAlternatives(questionId);
            }
        });
    }

    @Override
    public ValidationResult createPersianTypingQuestion(final String chapterId, final String prompt, final String modelAnswer,
                                                          final List<AlternativeAnswerDTO> alternatives) throws RemoteException {
        return executeWriteValidation("createPersianTypingQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.createPersianTypingQuestion(chapterId, prompt, modelAnswer, toPersianTypingAlternatives(alternatives));
            }
        });
    }

    @Override
    public ValidationResult updatePersianTypingQuestion(final String questionId, final String prompt, final String modelAnswer,
                                                          final List<AlternativeAnswerDTO> alternatives) throws RemoteException {
        return executeWriteValidation("updatePersianTypingQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.updatePersianTypingQuestion(questionId, prompt, modelAnswer, toPersianTypingAlternatives(alternatives));
            }
        });
    }

    @Override
    public String getPersianTypingDeleteWarning(final String questionId) throws RemoteException {
        return executeRead("getPersianTypingDeleteWarning", new Operation<String>() {
            @Override
            public String run() {
                return delegate.getPersianTypingDeleteWarning(questionId);
            }
        });
    }

    @Override
    public ValidationResult deletePersianTypingQuestion(final String questionId, final boolean confirmed) throws RemoteException {
        return executeWriteValidation("deletePersianTypingQuestion", new Operation<ValidationResult>() {
            @Override
            public ValidationResult run() {
                return delegate.deletePersianTypingQuestion(questionId, confirmed);
            }
        });
    }

    @Override
    public boolean movePersianTypingQuestionUp(final String chapterId, final String questionId) throws RemoteException {
        return executeWrite("movePersianTypingQuestionUp", new Operation<Boolean>() {
            @Override
            public Boolean run() {
                return delegate.movePersianTypingQuestionUp(chapterId, questionId);
            }
        });
    }

    @Override
    public boolean movePersianTypingQuestionDown(final String chapterId, final String questionId) throws RemoteException {
        return executeWrite("movePersianTypingQuestionDown", new Operation<Boolean>() {
            @Override
            public Boolean run() {
                return delegate.movePersianTypingQuestionDown(chapterId, questionId);
            }
        });
    }

    // --- UC-10: Browse, Select, and Read a Chapter ---

    @Override
    public List<ChapterDTO> getLearnerChapters() throws RemoteException {
        return executeRead("getLearnerChapters", new Operation<List<ChapterDTO>>() {
            @Override
            public List<ChapterDTO> run() {
                return toChapterDTOs(delegate.getLearnerChapters());
            }
        });
    }

    @Override
    public ChapterDTO getLearnerChapter(final String chapterId) throws RemoteException {
        return executeRead("getLearnerChapter", new Operation<ChapterDTO>() {
            @Override
            public ChapterDTO run() {
                Chapter ch = delegate.getLearnerChapter(chapterId);
                return (ch != null) ? new ChapterDTO(ch.getChapterId(), ch.getTitle()) : null;
            }
        });
    }

    @Override
    public List<ChapterComponentDTO> getLearnerChapterComponents(final String chapterId) throws RemoteException {
        return executeRead("getLearnerChapterComponents", new Operation<List<ChapterComponentDTO>>() {
            @Override
            public List<ChapterComponentDTO> run() {
                List<ChapterComponent> components = delegate.getLearnerChapterComponents(chapterId);
                if (components == null || components.isEmpty()) {
                    return Collections.emptyList();
                }
                List<ChapterComponentDTO> dtos = new ArrayList<>(components.size());
                for (ChapterComponent c : components) {
                    if (c != null) {
                        dtos.add(new ChapterComponentDTO(
                                c.getComponentId(), c.getChapterId(), c.getType(), c.getOrderIndex(), c.getContent()
                        ));
                    }
                }
                return dtos;
            }
        });
    }

    @Override
    public List<GlossaryEntryDTO> getLearnerChapterGlossary(final String chapterId) throws RemoteException {
        return executeRead("getLearnerChapterGlossary", new Operation<List<GlossaryEntryDTO>>() {
            @Override
            public List<GlossaryEntryDTO> run() {
                List<GlossaryEntry> entries = delegate.getLearnerChapterGlossary(chapterId);
                if (entries == null || entries.isEmpty()) {
                    return Collections.emptyList();
                }
                List<GlossaryEntryDTO> dtos = new ArrayList<>(entries.size());
                for (GlossaryEntry e : entries) {
                    if (e != null) {
                        dtos.add(new GlossaryEntryDTO(
                                e.getEntryId(), e.getChapterId(), e.getPersianWord(), e.getUrduMeaning()
                        ));
                    }
                }
                return dtos;
            }
        });
    }

    @Override
    public boolean canAttemptExercise(final String chapterId) throws RemoteException {
        return executeRead("canAttemptExercise", new Operation<Boolean>() {
            @Override
            public Boolean run() {
                return delegate.canAttemptExercise(chapterId);
            }
        });
    }

    // --- UC-11 & UC-12: Exercise Delivery & Authoritative Evaluation ---

    @Override
    public ExercisePresentationDTO getExercisePresentation(final String chapterId) throws RemoteException {
        return executeRead("getExercisePresentation", new Operation<ExercisePresentationDTO>() {
            @Override
            public ExercisePresentationDTO run() {
                return delegate.getExercisePresentation(chapterId);
            }
        });
    }

    @Override
    public ExerciseResultDTO submitExercise(final ExerciseSubmissionDTO submission) throws RemoteException {
        return executeRead("submitExercise", new Operation<ExerciseResultDTO>() {
            @Override
            public ExerciseResultDTO run() {
                return delegate.submitExercise(submission);
            }
        });
    }

    // --- Execution & Exception Sanitization Helpers ---

    private interface Operation<T> {
        T run();
    }

    private <T> T executeRead(String operationName, Operation<T> op) {
        try {
            return op.run();
        } catch (BusinessException be) {
            throw be;
        } catch (DataAccessException dae) {
            LOGGER.log(Level.SEVERE, "Database error during " + operationName, dae);
            throw new RemoteServiceException("SERVICE_ERROR", null, "A server data error occurred. Please try again.");
        } catch (RuntimeException ex) {
            LOGGER.log(Level.SEVERE, "Unexpected server error during " + operationName, ex);
            throw new RemoteServiceException("SERVICE_ERROR", null, "An unexpected server error occurred.");
        }
    }

    private ValidationResult executeWriteValidation(String operationName, Operation<ValidationResult> op) {
        if (!useTransactions) {
            return executeRead(operationName, op);
        }
        try {
            TransactionManager.begin();
            ValidationResult result = op.run();
            if (result != null && !result.isValid()) {
                TransactionManager.rollback();
            } else {
                TransactionManager.commit();
            }
            return result;
        } catch (BusinessException be) {
            TransactionManager.rollback();
            throw be;
        } catch (DataAccessException | SQLException dbFailure) {
            TransactionManager.rollback();
            LOGGER.log(Level.SEVERE, "Database transaction failure during " + operationName, dbFailure);
            throw new RemoteServiceException("SERVICE_ERROR", null, "A server database error occurred. Changes were rolled back.");
        } catch (RuntimeException ex) {
            TransactionManager.rollback();
            LOGGER.log(Level.SEVERE, "Unexpected server transaction failure during " + operationName, ex);
            throw new RemoteServiceException("SERVICE_ERROR", null, "An unexpected server error occurred. Changes were rolled back.");
        }
    }

    private <T> T executeWrite(String operationName, Operation<T> op) {
        if (!useTransactions) {
            return executeRead(operationName, op);
        }
        try {
            TransactionManager.begin();
            T result = op.run();
            TransactionManager.commit();
            return result;
        } catch (BusinessException be) {
            TransactionManager.rollback();
            throw be;
        } catch (DataAccessException | SQLException dbFailure) {
            TransactionManager.rollback();
            LOGGER.log(Level.SEVERE, "Database transaction failure during " + operationName, dbFailure);
            throw new RemoteServiceException("SERVICE_ERROR", null, "A server database error occurred. Changes were rolled back.");
        } catch (RuntimeException ex) {
            TransactionManager.rollback();
            LOGGER.log(Level.SEVERE, "Unexpected server transaction failure during " + operationName, ex);
            throw new RemoteServiceException("SERVICE_ERROR", null, "An unexpected server error occurred. Changes were rolled back.");
        }
    }

    // --- DTO <-> Domain Mapping Helpers ---

    private List<ChapterDTO> toChapterDTOs(List<Chapter> chapters) {
        if (chapters == null || chapters.isEmpty()) {
            return Collections.emptyList();
        }
        List<ChapterDTO> dtos = new ArrayList<>(chapters.size());
        for (Chapter ch : chapters) {
            if (ch != null) {
                dtos.add(new ChapterDTO(ch.getChapterId(), ch.getTitle()));
            }
        }
        return dtos;
    }

    private QuestionDTO toQuestionDTO(com.persianlearning.dto.Question q) {
        if (q == null) {
            return null;
        }
        QuestionDTO dto = new QuestionDTO(q.getQuestionId(), q.getChapterId(), q.getExerciseType(), q.getPrompt(), q.getDisplayOrder());
        dto.setIncompleteSentence(q.getIncompleteSentence());
        dto.setModelAnswer(q.getModelAnswer());
        dto.setSourceText(q.getSourceText());
        return dto;
    }

    private List<McqOption> toMcqOptions(List<McqOptionDTO> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        List<McqOption> list = new ArrayList<>(dtos.size());
        for (McqOptionDTO d : dtos) {
            if (d != null) {
                list.add(new McqOption(d.getOptionId(), null, d.getOptionText(), d.isCorrect(), d.getOrderIndex()));
            }
        }
        return list;
    }

    private List<MatchingPair> toMatchingPairs(List<MatchingPairDTO> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        List<MatchingPair> list = new ArrayList<>(dtos.size());
        for (MatchingPairDTO d : dtos) {
            if (d != null) {
                list.add(new MatchingPair(d.getPairId(), null, d.getLeftItem(), d.getRightItem(), d.getOrderIndex()));
            }
        }
        return list;
    }

    private List<AlternativeCompletion> toCompletionAlternatives(List<AlternativeAnswerDTO> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        List<AlternativeCompletion> list = new ArrayList<>(dtos.size());
        for (AlternativeAnswerDTO d : dtos) {
            if (d != null) {
                list.add(new AlternativeCompletion(d.getAltId(), null, d.getAlternativeText(), d.getOrderIndex()));
            }
        }
        return list;
    }

    private List<AlternativeTranslation> toTranslationAlternatives(List<AlternativeAnswerDTO> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        List<AlternativeTranslation> list = new ArrayList<>(dtos.size());
        for (AlternativeAnswerDTO d : dtos) {
            if (d != null) {
                list.add(new AlternativeTranslation(d.getAltId(), null, d.getAlternativeText(), d.getOrderIndex()));
            }
        }
        return list;
    }

    private List<AlternativePersianTyping> toPersianTypingAlternatives(List<AlternativeAnswerDTO> dtos) {
        if (dtos == null) {
            return Collections.emptyList();
        }
        List<AlternativePersianTyping> list = new ArrayList<>(dtos.size());
        for (AlternativeAnswerDTO d : dtos) {
            if (d != null) {
                list.add(new AlternativePersianTyping(d.getAltId(), null, d.getAlternativeText(), d.getOrderIndex()));
            }
        }
        return list;
    }
}
