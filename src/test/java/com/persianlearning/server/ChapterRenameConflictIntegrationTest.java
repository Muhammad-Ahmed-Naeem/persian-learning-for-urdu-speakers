package com.persianlearning.server;

import com.persianlearning.contract.ConcurrencyConflictException;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.dto.ChapterDTO;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.net.ServerSocket;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Tag;
import static org.junit.jupiter.api.Assertions.*;

@Tag("integration")
class ChapterRenameConflictIntegrationTest {
    @Test void twoAdministratorsCannotOverwriteTheSameRevision() throws Exception {
        // Independent server objects share only MySQL, so a JVM lock cannot make the test pass.
        BusinessFacadeRmiService first = new BusinessFacadeRmiService(ServerMain.createBusinessFacade(), 0, true);
        BusinessFacadeRmiService second = new BusinessFacadeRmiService(ServerMain.createBusinessFacade(), 0, true);
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        ExecutorService clients = Executors.newFixedThreadPool(2);
        String title = "wp02-" + UUID.randomUUID();
        String id = null;
        RemoteBusinessFacade a = null;
        try {
            registry.rebind("a", first);
            registry.rebind("b", second);
            Registry remote = LocateRegistry.getRegistry("127.0.0.1", port);
            a = (RemoteBusinessFacade) remote.lookup("a");
            RemoteBusinessFacade b = (RemoteBusinessFacade) remote.lookup("b");
            assertTrue(a.createChapter(title).isValid());
            ChapterDTO original = a.getAllChapters().stream().filter(c -> title.equals(c.getTitle())).findFirst().get();
            id = original.getChapterId();
            ChapterDTO stale = b.getChapter(id);
            assertEquals(1, original.getVersion());
            assertTrue(a.renameChapter(id, title + "-A", original.getVersion()).isValid());
            ConcurrencyConflictException conflict = assertThrows(ConcurrencyConflictException.class,
                    () -> b.renameChapter(stale.getChapterId(), title + "-B", stale.getVersion()));
            assertEquals(1, conflict.getExpectedVersion());
            assertEquals(2, conflict.getActualVersion());
            ChapterDTO refreshed = b.getChapter(id);
            assertEquals(title + "-A", refreshed.getTitle());
            assertEquals(2, refreshed.getVersion());

            CyclicBarrier start = new CyclicBarrier(2);
            final RemoteBusinessFacade clientA = a;
            Future<Boolean> left = clients.submit(() -> race(clientA, refreshed, title + "-left", start));
            Future<Boolean> right = clients.submit(() -> race(b, refreshed, title + "-right", start));
            boolean leftWon = left.get(10, TimeUnit.SECONDS);
            assertNotEquals(leftWon, right.get(10, TimeUnit.SECONDS));
            ChapterDTO winner = a.getChapter(id);
            assertEquals(3, winner.getVersion());
            assertEquals(title + (leftWon ? "-left" : "-right"), winner.getTitle());
        } finally {
            try {
                clients.shutdownNow();
                if (id != null) a.deleteChapter(id, true);
            } finally {
                UnicastRemoteObject.unexportObject(registry, true);
                UnicastRemoteObject.unexportObject(first, true);
                UnicastRemoteObject.unexportObject(second, true);
            }
        }
    }

    private boolean race(RemoteBusinessFacade service, ChapterDTO chapter, String title, CyclicBarrier start)
            throws Exception {
        start.await(5, TimeUnit.SECONDS);
        try {
            assertTrue(service.renameChapter(chapter.getChapterId(), title, chapter.getVersion()).isValid());
            return true;
        } catch (ConcurrencyConflictException conflict) {
            assertEquals(3, conflict.getActualVersion());
            return false;
        }
    }
}
