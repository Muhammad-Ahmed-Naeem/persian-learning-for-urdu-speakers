package com.persianlearning.server;

import java.rmi.Remote;
import java.rmi.NoSuchObjectException;
import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.concurrent.CountDownLatch;
import java.util.logging.Level;
import java.util.logging.Logger;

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
import com.persianlearning.business.facade.IBusinessFacade;
import com.persianlearning.contract.ContractVersion;
import com.persianlearning.contract.TeacherEndpoint;
import com.persianlearning.dal.facade.DALFacade;
import com.persianlearning.dal.facade.IDALFacade;
import com.persianlearning.dal.factory.AbstractDAOFactory;
import com.persianlearning.dal.factory.IDAOFactory;

// WP-02: RMI Server entry point hosting BLL and DAL (AR-SV-01, AR-SV-02, AR-SV-10, AR-SV-11, AR-DP-08)
public class ServerMain {

    private static final Logger LOGGER = Logger.getLogger(ServerMain.class.getName());

    private final ServerConfig config;
    private Registry registry;
    private Registry teacherRegistry;
    private LearnerRmiService learnerService;
    private BusinessFacadeRmiService exportedService;

    public ServerMain(ServerConfig config) {
        this.config = config;
    }

    public static void main(String[] args) {
        ServerConfig config = ServerConfig.load();
        final ServerMain server = new ServerMain(config);
        final CountDownLatch stopLatch = new CountDownLatch(1);

        Runtime.getRuntime().addShutdownHook(new Thread(new Runnable() {
            @Override
            public void run() {
                server.stop();
                stopLatch.countDown();
            }
        }, "rmi-server-shutdown"));

        try {
            server.start();
            stopLatch.await();
        } catch (Exception ex) {
            LOGGER.log(Level.SEVERE, "Failed to start Persian Learning RMI Server: " + ex.getMessage(), ex);
            System.exit(1);
        }
    }

    public void start() throws RemoteException {
        System.setProperty("java.rmi.server.hostname", config.getServerHostname());

        IBusinessFacade businessFacade = createBusinessFacade();
        TeacherEndpoint sockets = new TeacherEndpoint();
        try {
            teacherRegistry = LocateRegistry.createRegistry(TeacherEndpoint.registryPort(), sockets, sockets);
            exportedService = new BusinessFacadeRmiService(businessFacade, 0, true, sockets);
            teacherRegistry.rebind(TeacherEndpoint.NAME, exportedService);
            learnerService = new LearnerRmiService(exportedService);
            Remote learnerStub = UnicastRemoteObject.exportObject(learnerService, config.getServicePort());
            registry = LocateRegistry.createRegistry(config.getRegistryPort());
            registry.rebind(config.getServiceName(), learnerStub);
        } catch (RemoteException | RuntimeException failure) {
            stop();
            throw failure;
        }

        LOGGER.info(String.format(
                "Persian Learning RMI Server ready [host=%s, registryPort=%d, servicePort=%d, binding=%s, contract=%s]",
                config.getServerHostname(),
                config.getRegistryPort(),
                config.getServicePort(),
                config.getServiceName(),
                ContractVersion.CURRENT
        ));
    }

    public void stop() {
        for (Remote object : new Remote[]{registry, teacherRegistry, learnerService, exportedService}) {
            if (object != null) {
                try {
                    UnicastRemoteObject.unexportObject(object, true);
                } catch (NoSuchObjectException ignored) { }
            }
        }
        registry = null;
        teacherRegistry = null;
        learnerService = null;
        exportedService = null;
        LOGGER.info("Persian Learning RMI Server stopped cleanly.");
    }

    public static IBusinessFacade createBusinessFacade() {
        IDAOFactory factory = AbstractDAOFactory.getInstance();
        IDALFacade dalFacade = new DALFacade(
                factory.createChapterDAO(),
                factory.createChapterComponentDAO(),
                factory.createGlossaryEntryDAO(),
                factory.createQuestionDAO(),
                factory.createMcqOptionDAO(),
                factory.createMatchingPairDAO(),
                factory.createAlternativeAnswerDAO(),
                factory.createExerciseConfigDAO(),
                factory.createLearnerChapterDAO(),
                factory.createExerciseAttemptDAO()
        );

        ChapterBO chapterBO = new ChapterBO(dalFacade);
        ChapterStructureBO structureBO = new ChapterStructureBO(dalFacade);
        ChapterContentBO contentBO = new ChapterContentBO(dalFacade);
        GlossaryBO glossaryBO = new GlossaryBO(dalFacade);
        ExerciseConfigBO exerciseConfigBO = new ExerciseConfigBO(dalFacade);
        McqBO mcqBO = new McqBO(dalFacade);
        MatchingBO matchingBO = new MatchingBO(dalFacade);
        SentenceCompletionBO sentenceCompletionBO = new SentenceCompletionBO(dalFacade);
        TranslationBO translationBO = new TranslationBO(dalFacade);
        PersianTypingBO persianTypingBO = new PersianTypingBO(dalFacade);
        LearnerChapterBO learnerChapterBO = new LearnerChapterBO(dalFacade);
        EvaluationBO evaluationBO = new EvaluationBO(dalFacade);
        ExerciseAttemptBO exerciseAttemptBO = new ExerciseAttemptBO(dalFacade, evaluationBO);
        ExerciseResultBO exerciseResultBO = new ExerciseResultBO();

        return new BusinessFacade(
                chapterBO, structureBO, contentBO, glossaryBO,
                exerciseConfigBO, mcqBO, matchingBO, sentenceCompletionBO,
                translationBO, persianTypingBO, learnerChapterBO,
                exerciseAttemptBO, exerciseResultBO
        );
    }
}
