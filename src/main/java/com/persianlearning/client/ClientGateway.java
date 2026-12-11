package com.persianlearning.client;

import com.persianlearning.contract.RemoteLearnerFacade;
import com.persianlearning.contract.RemoteBusinessFacade;

/** Connects to a compatible business service. Call off the Swing event thread. */
@FunctionalInterface
public interface ClientGateway {
    RemoteBusinessFacade connect();

    default RemoteLearnerFacade connectLearner() {
        return connect();
    }
}
