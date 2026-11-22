package com.persianlearning.dal.dao.mongo;

import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.model.McqOption;

import java.util.Collections;
import java.util.List;

// MongoDb support under the Abstract factory pattern
public class McqOptionMongoDAO implements IMcqOptionDAO {

    @Override
    public List<McqOption> getOptionsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return Collections.emptyList();
    }

    @Override
    public boolean addOption(McqOption option) {
        if (option == null || option.getQuestionId() == null || option.getOptionText() == null) {
            return false;
        }
        return true;
    }

    @Override
    public boolean updateOption(McqOption option) {
        if (option == null || option.getOptionId() == null || option.getOptionId().trim().isEmpty()) {
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteOption(String optionId) {
        if (optionId == null || optionId.trim().isEmpty()) {
            return false;
        }
        return true;
    }

    @Override
    public boolean deleteOptionsByQuestionId(String questionId) {
        if (questionId == null || questionId.trim().isEmpty()) {
            return false;
        }
        return true;
    }
}
