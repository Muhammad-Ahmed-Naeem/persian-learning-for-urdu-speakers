package com.persianlearning.dal.dao;

import com.persianlearning.model.McqOption;
import java.util.List;

public interface IMcqOptionDAO {
    List<McqOption> getOptionsByQuestionId(String questionId);
    boolean addOption(McqOption option);
    boolean updateOption(McqOption option);
    boolean deleteOption(String optionId);
    boolean deleteOptionsByQuestionId(String questionId);
}
