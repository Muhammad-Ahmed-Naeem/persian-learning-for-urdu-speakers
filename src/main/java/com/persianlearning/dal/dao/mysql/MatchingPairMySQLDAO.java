package com.persianlearning.dal.dao.mysql;

import com.persianlearning.dal.dao.IMatchingPairDAO;
import com.persianlearning.model.MatchingPair;

import java.util.Collections;
import java.util.List;

// UC-06 matching pair DAO (Member 2)
// Prototypes only - Member 2 will write the JDBC queries
public class MatchingPairMySQLDAO implements IMatchingPairDAO {

    @Override
    public List<MatchingPair> getPairsByQuestionId(String questionId) {
        // TODO: Member 2 fetch pairs for this question from matching_pair table
        return Collections.emptyList();
    }

    @Override
    public boolean addPair(MatchingPair pair) {
        // TODO: Member 2 insert pair into matching_pair table
        return false;
    }

    @Override
    public boolean updatePair(MatchingPair pair) {
        // TODO: Member 2 update pair details in matching_pair table
        return false;
    }

    @Override
    public boolean deletePair(String pairId) {
        // TODO: Member 2 delete single pair by pairId
        return false;
    }

    @Override
    public boolean deletePairsByQuestionId(String questionId) {
        // TODO: Member 2 delete all pairs for this question
        return false;
    }
}
