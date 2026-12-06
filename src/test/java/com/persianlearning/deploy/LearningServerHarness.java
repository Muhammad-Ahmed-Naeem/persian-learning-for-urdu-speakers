package com.persianlearning.deploy;

import java.net.ServerSocket;
import java.rmi.NotBoundException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

import com.persianlearning.business.bo.ChapterBO;
import com.persianlearning.business.bo.ChapterContentBO;
import com.persianlearning.business.bo.ChapterStructureBO;
import com.persianlearning.business.bo.EvaluationBO;
import com.persianlearning.business.bo.ExerciseAttemptBO;
import com.persianlearning.business.bo.ExerciseConfigBO;
import com.persianlearning.business.bo.ExerciseResultBO;
import com.persianlearning.business.bo.GlossaryBO;
import com.persianlearning.business.bo.LearnerChapterBO;
import com.persianlearning.business.bo.MatchingBO;
import com.persianlearning.business.bo.McqBO;
import com.persianlearning.business.bo.PersianTypingBO;
import com.persianlearning.business.bo.SentenceCompletionBO;
import com.persianlearning.business.bo.TranslationBO;
import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.server.BusinessFacadeRmiService;
import com.persianlearning.stubs.InMemoryDALFacade;

// Starts one in-memory RMI server on a free registry port and stops it after the test.
public final class LearningServerHarness {

    public static final String SERVICE_NAME = "PersianLearningFacade";

    private final InMemoryDALFacade store;
    private final BusinessFacade localFacade;
    private final BusinessFacadeRmiService exported;
    private final Registry registry;
    private final int registryPort;

    private LearningServerHarness(InMemoryDALFacade store, BusinessFacade localFacade,
                                  BusinessFacadeRmiService exported, Registry registry, int registryPort) {
        this.store = store;
        this.localFacade = localFacade;
        this.exported = exported;
        this.registry = registry;
        this.registryPort = registryPort;
    }

    public static LearningServerHarness start() throws RemoteException {
        return start(new InMemoryDALFacade());
    }

    public static LearningServerHarness start(InMemoryDALFacade store) throws RemoteException {
        System.setProperty("java.rmi.server.hostname", "localhost");
        BusinessFacade facade = wire(store);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(facade, 0, false);
        int port = freePort();
        Registry created = LocateRegistry.createRegistry(port);
        created.rebind(SERVICE_NAME, service);
        return new LearningServerHarness(store, facade, service, created, port);
    }

    public InMemoryDALFacade store() {
        return store;
    }

    public BusinessFacade localFacade() {
        return localFacade;
    }

    public int registryPort() {
        return registryPort;
    }

    public RemoteBusinessFacade lookup() throws Exception {
        Registry remote = LocateRegistry.getRegistry("localhost", registryPort);
        return (RemoteBusinessFacade) remote.lookup(SERVICE_NAME);
    }

    public void stop() throws RemoteException {
        try {
            registry.unbind(SERVICE_NAME);
        } catch (NotBoundException alreadyGone) {
            alreadyGone.getMessage();
        }
        try {
            UnicastRemoteObject.unexportObject(exported, true);
        } catch (java.rmi.NoSuchObjectException alreadyGone) {
            alreadyGone.getMessage();
        }
        try {
            UnicastRemoteObject.unexportObject(registry, true);
        } catch (java.rmi.NoSuchObjectException alreadyGone) {
            alreadyGone.getMessage();
        }
    }

    private static int freePort() {
        try {
            ServerSocket socket = new ServerSocket(0);
            int port = socket.getLocalPort();
            socket.close();
            return port;
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Could not reserve a free registry port for the test.", failure);
        }
    }

    private static BusinessFacade wire(InMemoryDALFacade dal) {
        return new BusinessFacade(
                new ChapterBO(dal),
                new ChapterStructureBO(dal),
                new ChapterContentBO(dal),
                new GlossaryBO(dal),
                new ExerciseConfigBO(dal),
                new McqBO(dal),
                new MatchingBO(dal),
                new SentenceCompletionBO(dal),
                new TranslationBO(dal),
                new PersianTypingBO(dal),
                new LearnerChapterBO(dal),
                new ExerciseAttemptBO(dal, new EvaluationBO(dal)),
                new ExerciseResultBO());
    }
}
