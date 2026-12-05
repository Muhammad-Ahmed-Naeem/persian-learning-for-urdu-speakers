package com.persianlearning.server.mapper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.persianlearning.contract.mapper.ExercisePresentationMapper;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.MatchingPair;
import com.persianlearning.dto.McqChoiceDTO;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;

// WP-02: Maps server Question entities into answer-safe ExercisePresentationDTO (AR-RC-06)
// Strips model answers, isCorrect flags, and accepted alternatives; shuffles matching choices.
public class ServerExercisePresentationMapper implements ExercisePresentationMapper<Question> {

    private final IDALFacade dalFacade;

    public ServerExercisePresentationMapper(IDALFacade dalFacade) {
        this.dalFacade = dalFacade;
    }

    @Override
    public ExerciseQuestionDTO toPresentationQuestion(Question question) {
        if (question == null) {
            return null;
        }
        ExerciseQuestionDTO dto = new ExerciseQuestionDTO(
                question.getQuestionId(),
                question.getChapterId(),
                question.getExerciseType(),
                question.getPrompt(),
                question.getDisplayOrder()
        );

        ExerciseType type = question.getExerciseType();
        if (type == ExerciseType.SENTENCE_COMPLETION) {
            dto.setIncompleteSentence(question.getIncompleteSentence());
        } else if (type == ExerciseType.TRANSLATION) {
            dto.setSourceText(question.getSourceText());
        } else if (type == ExerciseType.MULTIPLE_CHOICE && dalFacade != null) {
            List<McqOption> options = dalFacade.loadMcqOptions(question.getQuestionId());
            List<McqChoiceDTO> choices = new ArrayList<>();
            if (options != null) {
                List<McqOption> sorted = new ArrayList<>(options);
                sorted.sort(Comparator.comparingInt(McqOption::getOrderIndex));
                for (McqOption opt : sorted) {
                    if (opt != null) {
                        // Only optionId, optionText, orderIndex — isCorrect is intentionally omitted
                        choices.add(new McqChoiceDTO(opt.getOptionId(), opt.getOptionText(), opt.getOrderIndex()));
                    }
                }
            }
            dto.setMcqChoices(choices);
        } else if (type == ExerciseType.VOCABULARY_MATCHING && dalFacade != null) {
            List<MatchingPair> pairs = dalFacade.loadMatchingPairs(question.getQuestionId());
            List<String> leftItems = new ArrayList<>();
            List<String> rightChoices = new ArrayList<>();
            if (pairs != null) {
                List<MatchingPair> sorted = new ArrayList<>(pairs);
                sorted.sort(Comparator.comparingInt(MatchingPair::getOrderIndex));
                for (MatchingPair pair : sorted) {
                    if (pair != null) {
                        leftItems.add(pair.getLeftItem());
                        rightChoices.add(pair.getRightItem());
                    }
                }
            }
            // Shuffle right-hand choices so the presentation DTO does not leak correct pair order
            Collections.shuffle(rightChoices);
            dto.setMatchingLeftItems(leftItems);
            dto.setMatchingRightChoices(rightChoices);
        }

        return dto;
    }

    @Override
    public ExercisePresentationDTO toPresentation(String chapterId, String chapterTitle, List<Question> questions) {
        List<ExerciseQuestionDTO> mapped = new ArrayList<>();
        if (questions != null) {
            List<Question> sorted = new ArrayList<>(questions);
            sorted.sort(Comparator.comparingInt(Question::getDisplayOrder));
            for (Question q : sorted) {
                ExerciseQuestionDTO dto = toPresentationQuestion(q);
                if (dto != null) {
                    mapped.add(dto);
                }
            }
        }
        return new ExercisePresentationDTO(chapterId, chapterTitle, mapped);
    }
}
