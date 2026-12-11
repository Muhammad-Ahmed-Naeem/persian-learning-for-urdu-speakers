package com.persianlearning.client;

import com.persianlearning.contract.ContractVersion;
import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.contract.RemoteLearnerFacade;
import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;

public final class RmiClientGateway implements ClientGateway {
    private final ClientConfig config;

    public RmiClientGateway(ClientConfig config) {
        this.config = config;
    }

    /** Returns a usable stub only after the server passes the shared version check. */
    @Override
    public RemoteBusinessFacade connect() {
        return lookup(RemoteBusinessFacade.class);
    }

    @Override
    public RemoteLearnerFacade connectLearner() {
        return lookup(RemoteLearnerFacade.class);
    }

    private <S extends RemoteLearnerFacade> S lookup(Class<S> contract) {
        Remote binding;
        try {
            binding = LocateRegistry.getRegistry(config.host, config.registryPort).lookup(config.serviceName);
        } catch (NotBoundException error) {
            throw new RemoteAccessException("Service " + config.serviceName + " is missing from the registry.", error);
        } catch (RemoteException error) {
            throw new RemoteAccessException("Cannot reach the RMI registry at " + config.host + ":" + config.registryPort + ".", error);
        }
        if (!contract.isInstance(binding)) {
            throw new RemoteAccessException("The registered service has the wrong interface.");
        }
        S remote = contract.cast(binding);
        String version;
        try {
            version = remote.getContractVersion();
        } catch (RemoteException error) {
            throw new RemoteAccessException("The service was found, but its version check failed.", error);
        }
        if (!ContractVersion.isCompatible(ContractVersion.CURRENT, version)) {
            throw new RemoteAccessException("Incompatible contract versions (client " + ContractVersion.CURRENT
                    + ", server " + version + ").");
        }
        java.util.logging.Logger.getLogger(RmiClientGateway.class.getName()).info(
                "RMI connection established: client contract " + ContractVersion.CURRENT + ", server contract " + version);
        return remote;
    }
}
