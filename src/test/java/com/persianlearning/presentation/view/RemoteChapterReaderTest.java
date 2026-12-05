package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.RmiClientGateway;
import com.persianlearning.dal.exception.DataAccessException;
import com.persianlearning.dto.*;
import com.persianlearning.server.BusinessFacadeRmiService;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.BooleanSupplier;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static com.persianlearning.presentation.view.NavigationTestSupport.onEdt;
import static org.junit.jupiter.api.Assertions.*;

class RemoteChapterReaderTest {
    @TempDir Path directory;

    @Test void switchesChaptersAcrossRmiAndDistinguishesReadFailures() throws Exception {
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        java.util.concurrent.atomic.AtomicInteger listReads = new java.util.concurrent.atomic.AtomicInteger();
        BusinessFacade delegate = new BusinessFacade(null, null, null, null) {
            @Override public List<Chapter> getLearnerChapters() {
                if (listReads.incrementAndGet() == 1) throw new DataAccessException("temporary list failure", null);
                return Arrays.asList(new Chapter("a","A"),new Chapter("b","B"),new Chapter("c","C"));
            }
            @Override public List<ChapterComponent> getLearnerChapterComponents(String id) {
                if (id.equals("a")) {
                    entered.countDown();
                    try { release.await(5, TimeUnit.SECONDS); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); }
                }
                if (id.equals("c")) throw new DataAccessException("test read failure", null);
                return Arrays.asList(new ChapterComponent("1", id, ComponentType.PERSIAN_READING, 0, id+" first"),
                        new ChapterComponent("2", id, ComponentType.URDU_EXPLANATION, 1, id+" second"));
            }
            @Override public List<GlossaryEntry> getLearnerChapterGlossary(String id) {
                if (id.equals("c")) throw new DataAccessException("test glossary failure", null);
                return Collections.singletonList(new GlossaryEntry("word",id,"سلام",id));
            }
            @Override public boolean canAttemptExercise(String id) { return id.equals("b"); }
        };
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(delegate,0,false);
        LearnerChapterView view = onEdt(LearnerChapterView::new);
        try {
            registry.rebind("Reader", service);
            Path config = directory.resolve("client.properties");
            Files.write(config, Arrays.asList("rmi.registry.port="+port,"rmi.service.name=Reader"), StandardCharsets.UTF_8);
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load(config));
            onEdt(() -> {
                view.setOnProceedToExercise((id,title) -> () -> {});
                view.openRemoteLibrary(gateway);
                return null;
            });
            javax.swing.JButton retry = onEdt(() -> NavigationTestSupport.named(
                    view.getOpenChapterButton().getParent(), "learner.retryChapterList", javax.swing.JButton.class));
            await(retry::isVisible);
            assertEquals(1, listReads.get());
            assertEquals(0, (int) onEdt(() -> view.getChaptersModel().size()));
            onEdt(() -> { retry.doClick(0); assertFalse(retry.isVisible()); return null; });
            await(() -> view.getChaptersModel().size() == 3);
            assertEquals(2, listReads.get());
            select(view,0);
            assertTrue(entered.await(5,TimeUnit.SECONDS));
            select(view,1);
            await(() -> view.getReadingPane().getText().contains("b second")
                    && view.getGlossaryModel().getRowCount()==1
                    && "b".equals(view.getGlossaryModel().getValueAt(0,1))
                    && view.getProceedButton().isEnabled());
            release.countDown();
            assertTrue(onEdt(() -> view.getReadingPane().getText().indexOf("b first")
                    < view.getReadingPane().getText().indexOf("b second")));
            select(view,2);
            await(() -> view.getGlossaryStatusLabel().getText().contains("لوڈ نہیں")
                    && view.getReadingStatusLabel().getText().contains("لوڈ نہیں"));
            assertFalse(onEdt(() -> view.getProceedButton().isEnabled()));
            assertEquals(0,(int)onEdt(() -> view.getGlossaryModel().getRowCount()));
            UnicastRemoteObject.unexportObject(service,true);
            onEdt(() -> { view.loadChapters(); return null; });
            await(() -> view.getStatusLabel().getText().contains("پرانے"));
            assertFalse(onEdt(retry::isVisible));
        } finally {
            release.countDown();
            onEdt(() -> { view.setVisible(false); return null; });
            try { UnicastRemoteObject.unexportObject(service,true); } catch(java.rmi.NoSuchObjectException ignored) {}
            UnicastRemoteObject.unexportObject(registry,true);
        }
    }

    private void select(LearnerChapterView view,int index) throws Exception {
        onEdt(() -> { view.getChaptersList().setSelectedIndex(index); return null; });
    }

    private void await(BooleanSupplier condition) throws Exception {
        long deadline = System.nanoTime()+TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime()<deadline) {
            if (onEdt(condition::getAsBoolean)) return;
            Thread.sleep(20);
        }
        fail("Reader did not reach the expected state");
    }
}
