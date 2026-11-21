package com.persianlearning.dal.dao;

import com.persianlearning.model.MatchingPair;
import java.util.List;

public interface IMatchingPairDAO {
    List<MatchingPair> getPairsByQuestionId(String questionId);
    boolean addPair(MatchingPair pair);
    boolean updatePair(MatchingPair pair);
    boolean deletePair(String pairId);
    boolean deletePairsByQuestionId(String questionId);
}
