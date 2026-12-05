package com.persianlearning.client;

import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.contract.RemoteServiceException;
import java.lang.reflect.Proxy;
import java.rmi.RemoteException;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RemoteTaskRunnerTest {
    private final BlockingQueue<RemoteTaskRunner.Status> states = new LinkedBlockingQueue<>();
    private final BlockingQueue<Exception> failures = new LinkedBlockingQueue<>();
    private final AtomicInteger lookups = new AtomicInteger();
    private final RemoteBusinessFacade stub = (RemoteBusinessFacade) Proxy.newProxyInstance(
            getClass().getClassLoader(), new Class<?>[]{RemoteBusinessFacade.class},
            (proxy, method, args) -> { throw new AssertionError("Unexpected call: " + method); });
    private final RemoteTaskRunner runner = new RemoteTaskRunner(() -> {
        assertFalse(SwingUtilities.isEventDispatchThread());
        lookups.incrementAndGet();
        return stub;
    }, state -> {
        assertTrue(SwingUtilities.isEventDispatchThread());
        states.add(state);
    });

    private void failed(Exception error) {
        assertTrue(SwingUtilities.isEventDispatchThread());
        failures.add(error);
    }

    private void connect() throws Exception {
        SwingUtilities.invokeAndWait(() -> runner.connect(this::failed));
        assertEquals(RemoteTaskRunner.Status.CONNECTING, states.poll(3, TimeUnit.SECONDS));
        assertEquals(RemoteTaskRunner.Status.CONNECTED, states.poll(3, TimeUnit.SECONDS));
    }

    @Test void slowReadLeavesEdtResponsiveAndDeliversResultOnEdt() throws Exception {
        connect();
        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);
        BlockingQueue<String> results = new LinkedBlockingQueue<>();
        SwingUtilities.invokeAndWait(() -> runner.read(service -> {
            assertSame(stub, service);
            assertFalse(SwingUtilities.isEventDispatchThread());
            entered.countDown();
            try {
                assertTrue(release.await(3, TimeUnit.SECONDS));
            } catch (InterruptedException error) {
                throw new AssertionError(error);
            }
            return "chapter";
        }, value -> {
            assertTrue(SwingUtilities.isEventDispatchThread());
            results.add(value);
        }, this::failed));
        assertTrue(entered.await(3, TimeUnit.SECONDS));
        SwingUtilities.invokeAndWait(release::countDown);
        assertEquals("chapter", results.poll(3, TimeUnit.SECONDS));
    }

    @Test void lateReadFromPreviousConnectionCannotReplaceCurrentData() throws Exception {
        connect();
        CountDownLatch running = new CountDownLatch(1);
        CountDownLatch finish = new CountDownLatch(1);
        BlockingQueue<String> results = new LinkedBlockingQueue<>();
        SwingUtilities.invokeAndWait(() -> runner.read(service -> {
            running.countDown();
            try {
                if (!finish.await(5, TimeUnit.SECONDS)) throw new AssertionError("Read timed out");
            } catch (InterruptedException error) { throw new AssertionError(error); }
            return "old";
        }, results::add, this::failed));
        try {
            assertTrue(running.await(3, TimeUnit.SECONDS));
            SwingUtilities.invokeAndWait(() -> runner.read(service -> { throw new RemoteException(); },
                    value -> fail(), this::failed));
            assertEquals(RemoteTaskRunner.Status.DISCONNECTED, states.poll(3, TimeUnit.SECONDS));
            assertNotNull(failures.poll(3, TimeUnit.SECONDS));
            connect();
        } finally {
            finish.countDown();
        }
        assertInstanceOf(RemoteAccessException.class, failures.poll(3, TimeUnit.SECONDS));
        assertTrue(results.isEmpty());
    }

    @Test void reconnectDoesNotReplayAnUncertainWrite() throws Exception {
        connect();
        AtomicInteger writes = new AtomicInteger();
        RemoteTaskRunner.Operation<Boolean> write = service -> {
            assertFalse(SwingUtilities.isEventDispatchThread());
            writes.incrementAndGet();
            throw new RemoteException("Reply lost");
        };
        SwingUtilities.invokeAndWait(() -> runner.write(write, value -> fail(), this::failed));
        assertEquals(RemoteTaskRunner.Status.DISCONNECTED, states.poll(3, TimeUnit.SECONDS));
        assertTrue(((RemoteAccessException) failures.poll(3, TimeUnit.SECONDS)).isOutcomeUnknown());
        SwingUtilities.invokeAndWait(() -> runner.write(write, value -> fail(), this::failed));
        assertFalse(((RemoteAccessException) failures.poll(3, TimeUnit.SECONDS)).isOutcomeUnknown());
        connect();
        assertEquals(2, lookups.get());
        assertEquals(1, writes.get());
    }

    @Test void refusedConnectionIsKnownUnsentButServerWrappedFailureIsUncertain() throws Exception {
        connect();
        java.rmi.ConnectException refused = new java.rmi.ConnectException("Connection refused");
        SwingUtilities.invokeAndWait(() -> runner.write(service -> { throw refused; }, value -> fail(), this::failed));
        assertEquals(RemoteTaskRunner.Status.DISCONNECTED, states.poll(3, TimeUnit.SECONDS));
        assertFalse(((RemoteAccessException) failures.poll(3, TimeUnit.SECONDS)).isOutcomeUnknown());

        connect();
        SwingUtilities.invokeAndWait(() -> runner.write(service -> {
            throw new java.rmi.ServerException("Server failed after dispatch", refused);
        }, value -> fail(), this::failed));
        assertTrue(((RemoteAccessException) failures.poll(3, TimeUnit.SECONDS)).isOutcomeUnknown());
    }

    @Test void serverRejectionPreservesTheConnectionAndError() throws Exception {
        connect();
        RemoteServiceException rejected = new RemoteServiceException("Invalid change");
        SwingUtilities.invokeAndWait(() -> runner.write(service -> { throw rejected; },
                value -> fail(), this::failed));
        assertSame(rejected, failures.poll(3, TimeUnit.SECONDS));
        BlockingQueue<String> results = new LinkedBlockingQueue<>();
        SwingUtilities.invokeAndWait(() -> runner.read(service -> "ready", results::add, this::failed));
        assertEquals("ready", results.poll(3, TimeUnit.SECONDS));
        assertTrue(states.isEmpty());
    }
}
