package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IMcqOptionDAO;
import com.persianlearning.model.McqOption;

import java.util.Collections;
import java.util.List;

// UC-05 MCQ options DAO (Ahmed Naeem)
// Prototypes only - Ahmed will implement the queries for mcq_option table
public class McqOptionMySQLDAO implements IMcqOptionDAO {

    @Override
    public List<McqOption> getOptionsByQuestionId(String questionId) {
        // TODO: Ahmed query options for this question ordered by index
        return Collections.emptyList();
    }

    @Override
    public boolean addOption(McqOption option) {
        // TODO: Ahmed insert option row into mcq_option table
        return false;
    }

    @Override
    public boolean updateOption(McqOption option) {
        // TODO: Ahmed update option text and is_correct flag
        return false;
    }

    @Override
    public boolean deleteOption(String optionId) {
        // TODO: Ahmed delete single option by optionId
        return false;
    }

    @Override
    public boolean deleteOptionsByQuestionId(String questionId) {
        // TODO: Ahmed delete all options belonging to questionId
        return false;
    }
}
