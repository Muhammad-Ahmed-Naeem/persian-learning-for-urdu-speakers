package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.McqOption;

public interface IMcqOptionDAO {
    List<McqOption> getOptionsByQuestionId(String questionId);
    boolean addOption(McqOption option);
    boolean updateOption(McqOption option);
    boolean deleteOption(String optionId);
    boolean deleteOptionsByQuestionId(String questionId);
}
