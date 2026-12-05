package com.persianlearning.contract;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.persianlearning.contract.mapper.CommandMapper;
import com.persianlearning.contract.mapper.DtoMapper;
import com.persianlearning.contract.mapper.ExercisePresentationMapper;
import com.persianlearning.contract.mapper.ResultMapper;
import com.persianlearning.contract.mapper.SubmissionMapper;
import com.persianlearning.dto.Chapter;
import com.persianlearning.dto.ChapterDTO;
import com.persianlearning.dto.ExercisePresentationDTO;
import com.persianlearning.dto.ExerciseQuestionDTO;
import com.persianlearning.dto.ExerciseResultDTO;
import com.persianlearning.dto.ExerciseSubmissionDTO;
import com.persianlearning.dto.ExerciseType;
import com.persianlearning.dto.LearnerResponseDTO;
import com.persianlearning.dto.McqChoiceDTO;
import com.persianlearning.dto.MultipleChoiceQuestion;
import com.persianlearning.dto.McqOption;
import com.persianlearning.dto.Question;
import com.persianlearning.dto.QuestionResultDTO;
import com.persianlearning.dto.QuestionStatus;

public class ContractVersionAndMapperTest {

    @Test
    public void contractVersionChecksMajorCompatibilityAndRejectsMalformedStrings() {
        ContractVersion v10 = ContractVersion.parse("1.0");
        assertEquals("2.0", ContractVersion.current().asString());
        assertEquals("1.0", v10.asString());
        assertTrue(v10.isCompatibleWith(ContractVersion.parse("1.3")));
        assertFalse(v10.isCompatibleWith(ContractVersion.parse("2.0")));
        assertFalse(v10.isCompatibleWith(null));

        assertTrue(ContractVersion.isCompatible("1.0", "1.1"));
        assertFalse(ContractVersion.isCompatible("1.0", "2.0"));
        assertFalse(ContractVersion.isCompatible("1.0", ""));
        assertFalse(ContractVersion.isCompatible(null, "1.0"));
        assertFalse(ContractVersion.isCompatible("abc", "1.0"));

        assertThrows(IllegalArgumentException.class, () -> new ContractVersion(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> ContractVersion.parse("1"));
        assertThrows(IllegalArgumentException.class, () -> ContractVersion.parse("1.x"));
    }

    @Test
    public void dtoMapperHandlesNullEmptyAndValidCollections() {
        DtoMapper<Chapter, ChapterDTO> chapterMapper = new DtoMapper<Chapter, ChapterDTO>() {
            @Override
            public ChapterDTO toDto(Chapter source) {
                return new ChapterDTO(source.getChapterId(), source.getTitle());
            }
        };

        assertTrue(chapterMapper.toDtoList(null).isEmpty());
        assertTrue(chapterMapper.toDtoList(Collections.<Chapter>emptyList()).isEmpty());

        List<ChapterDTO> dtos = chapterMapper.toDtoList(Arrays.asList(
                new Chapter("ch-1", "باب اول"),
                null,
                new Chapter("ch-2", "باب دوم")));
        assertEquals(2, dtos.size());
        assertEquals("باب اول", dtos.get(0).getTitle());
        assertEquals("ch-2", dtos.get(1).getChapterId());
    }

    @Test
    public void commandPresentationSubmissionAndResultMappingContractsWorkWithHandWrittenImplementations() {
        CommandMapper<ChapterDTO, String> renameCmdMapper = new CommandMapper<ChapterDTO, String>() {
            @Override
            public String toCommand(ChapterDTO dto) {
                return dto.getChapterId() + ":" + dto.getTitle() + ":v" + dto.getVersion();
            }
        };
        assertEquals("ch-1:New Title:v2", renameCmdMapper.toCommand(new ChapterDTO("ch-1", "New Title", 2)));

        ExercisePresentationMapper<Question> presMapper = new ExercisePresentationMapper<Question>() {
            @Override
            public ExerciseQuestionDTO toPresentationQuestion(Question q) {
                ExerciseQuestionDTO dto = new ExerciseQuestionDTO(
                        q.getQuestionId(), q.getChapterId(), q.getExerciseType(), q.getPrompt(), q.getDisplayOrder());
                if (q instanceof MultipleChoiceQuestion) {
                    MultipleChoiceQuestion mcq = (MultipleChoiceQuestion) q;
                    java.util.List<McqChoiceDTO> choices = new java.util.ArrayList<>();
                    for (McqOption opt : mcq.getOptions()) {
                        choices.add(new McqChoiceDTO(opt.getOptionId(), opt.getOptionText(), opt.getOrderIndex()));
                    }
                    dto.setMcqChoices(choices);
                }
                return dto;
            }

            @Override
            public ExercisePresentationDTO toPresentation(String chapterId, String chapterTitle, List<Question> questions) {
                java.util.List<ExerciseQuestionDTO> mapped = new java.util.ArrayList<>();
                for (Question q : questions) {
                    mapped.add(toPresentationQuestion(q));
                }
                return new ExercisePresentationDTO(chapterId, chapterTitle, mapped);
            }
        };

        MultipleChoiceQuestion mcq = new MultipleChoiceQuestion("q-1", "ch-1", "معنی؟", 1);
        mcq.setOptions(Arrays.asList(
                new McqOption("o-1", "q-1", "پانی", true, 1),
                new McqOption("o-2", "q-1", "آگ", false, 2)));
        ExercisePresentationDTO pres = presMapper.toPresentation("ch-1", "Chapter 1", Arrays.<Question>asList(mcq));
        assertEquals(2, pres.getQuestions().get(0).getMcqChoices().size());
        assertEquals("پانی", pres.getQuestions().get(0).getMcqChoices().get(0).getOptionText());

        SubmissionMapper<Map<String, String>, ExerciseSubmissionDTO> subMapper =
                new SubmissionMapper<Map<String, String>, ExerciseSubmissionDTO>() {
                    @Override
                    public ExerciseSubmissionDTO toSubmission(Map<String, String> state) {
                        ExerciseSubmissionDTO sub = new ExerciseSubmissionDTO("ch-1");
                        for (Map.Entry<String, String> e : state.entrySet()) {
                            LearnerResponseDTO r = new LearnerResponseDTO(e.getKey(), ExerciseType.MULTIPLE_CHOICE);
                            r.setSelectedOptionId(e.getValue());
                            sub.putResponse(e.getKey(), r);
                        }
                        return sub;
                    }

                    @Override
                    public ExerciseSubmissionDTO fromSubmission(ExerciseSubmissionDTO submission) {
                        return submission;
                    }
                };
        Map<String, String> localState = new HashMap<>();
        localState.put("q-1", "o-1");
        ExerciseSubmissionDTO builtSub = subMapper.toSubmission(localState);
        assertEquals("o-1", subMapper.fromSubmission(builtSub).getResponse("q-1").getSelectedOptionId());

        ResultMapper<ExerciseResultDTO, String> summaryMapper = new ResultMapper<ExerciseResultDTO, String>() {
            @Override
            public String mapResult(ExerciseResultDTO source) {
                return source.getChapterId() + "=" + source.getRoundedOverallScore() + "%";
            }
        };
        ExerciseResultDTO res = new ExerciseResultDTO(
                "ch-1", "Chapter 1", 100.0, 1, 1, 0,
                Collections.singletonList(new QuestionResultDTO("q-1", ExerciseType.MULTIPLE_CHOICE, "معنی؟", 1,
                        "پانی", "پانی", 100.0, QuestionStatus.CORRECT, null)));
        assertEquals("ch-1=100%", summaryMapper.mapResult(res));
    }
}
