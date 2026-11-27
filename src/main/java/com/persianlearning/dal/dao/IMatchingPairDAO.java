package com.persianlearning.dal.dao;

import java.util.List;

import com.persianlearning.dto.MatchingPair;

public interface IMatchingPairDAO {
    List<MatchingPair> getPairsByQuestionId(String questionId);
    boolean addPair(MatchingPair pair);
    boolean updatePair(MatchingPair pair);
    boolean deletePair(String pairId);
    boolean deletePairsByQuestionId(String questionId);
}
