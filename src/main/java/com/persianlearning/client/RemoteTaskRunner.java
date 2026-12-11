package com.persianlearning.client;

import com.persianlearning.contract.RemoteAccessException;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.contract.RemoteLearnerFacade;
import java.rmi.RemoteException;
import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** UI commands and status changes are confined to the Swing event thread. */
public final class RemoteTaskRunner {
    public enum Status { DISCONNECTED, CONNECTING, CONNECTED }

    @FunctionalInterface
    public interface Operation<T> {
        T invoke(RemoteBusinessFacade service) throws RemoteException;
    }

    @FunctionalInterface
    public interface LearnerOperation<T> {
        T invoke(RemoteLearnerFacade service) throws RemoteException;
    }

    private final Callable<? extends RemoteLearnerFacade> connectService;
    private final Consumer<Status> statusChanged;
    private Status status = Status.DISCONNECTED;
    private RemoteLearnerFacade service;
    private long generation;

    public RemoteTaskRunner(ClientGateway gateway, Consumer<Status> statusChanged) {
        this(gateway, statusChanged, false);
    }

    RemoteTaskRunner(ClientGateway gateway, Consumer<Status> statusChanged, boolean learner) {
        this.connectService = learner ? gateway::connectLearner : gateway::connect;
        this.statusChanged = statusChanged;
    }

    public boolean isConnected() {
        requireEdt();
        return status == Status.CONNECTED;
    }

    public void connect(Consumer<Exception> failure) {
        requireEdt();
        if (status != Status.DISCONNECTED) {
            return;
        }
        generation++;
        changeStatus(Status.CONNECTING);
        background(connectService, connected -> {
            service = connected;
            changeStatus(Status.CONNECTED);
        }, error -> {
            changeStatus(Status.DISCONNECTED);
            failure.accept(error);
        });
    }

    public <T> Future<?> read(Operation<T> operation, Consumer<T> success, Consumer<Exception> failure) {
        return invoke(s -> operation.invoke((RemoteBusinessFacade) s), false, success, failure);
    }

    public <T> void write(Operation<T> operation, Consumer<T> success, Consumer<Exception> failure) {
        invoke(s -> operation.invoke((RemoteBusinessFacade) s), true, success, failure);
    }

    public <T> Future<?> readLesson(LearnerOperation<T> operation, Consumer<T> success, Consumer<Exception> failure) {
        return invoke(operation, false, success, failure);
    }

    public <T> void submitLesson(LearnerOperation<T> operation, Consumer<T> success, Consumer<Exception> failure) {
        invoke(operation, true, success, failure);
    }

    private <T> Future<?> invoke(LearnerOperation<T> operation, boolean write, Consumer<T> success, Consumer<Exception> failure) {
        requireEdt();
        if (status != Status.CONNECTED) {
            failure.accept(new RemoteAccessException("Connect to the server before trying this operation."));
            return null;
        }
        RemoteLearnerFacade target = service;
        long started = generation;
        return background(() -> operation.invoke(target), result -> {
            if (!write && (started != generation || status != Status.CONNECTED)) {
                failure.accept(new RemoteAccessException("The connection changed. Refresh to load current data."));
            } else {
                success.accept(result);
            }
        }, error -> {
            if (error instanceof RemoteException) {
                if (generation == started && status == Status.CONNECTED) {
                    service = null;
                    changeStatus(Status.DISCONNECTED);
                }
                // Only the top-level transport exception identifies a refused connection.
                // A server exception may wrap the same cause after the operation has started.
                boolean refused = error instanceof java.rmi.ConnectException;
                boolean unknown = write && !refused;
                String message = "Connection lost while reading from the server.";
                if (write) {
                    message = unknown ? "Connection lost. The outcome of this change is unknown."
                            : "The server refused the connection. Reconnect before sending the change.";
                }
                failure.accept(new RemoteAccessException(message, error, unknown));
            } else {
                failure.accept(error);
            }
        });
    }

    public static String failureMessage(Exception error) {
        if (error instanceof com.persianlearning.contract.ConcurrencyConflictException) {
            return "Another administrator changed this item. " + error.getMessage();
        }
        if (error instanceof com.persianlearning.contract.RemoteServiceException) {
            return "Server error: " + error.getMessage();
        }
        if (error instanceof com.persianlearning.business.exception.BusinessException) {
            return "Request rejected: " + error.getMessage();
        }
        return error.getMessage();
    }

    private void changeStatus(Status value) {
        status = value;
        statusChanged.accept(value);
    }

    private static void requireEdt() {
        if (!SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Start client UI commands on the Swing event thread.");
        }
    }

    public static <T> Future<?> background(Callable<T> task, Consumer<T> success, Consumer<Exception> failure) {
        SwingWorker<T, Void> worker = new SwingWorker<T, Void>() {
            protected T doInBackground() throws Exception {
                return task.call();
            }

            protected void done() {
                if (isCancelled()) return;
                T result;
                try {
                    result = get();
                } catch (ExecutionException error) {
                    Throwable cause = error.getCause();
                    if (cause instanceof Error) {
                        throw (Error) cause;
                    }
                    failure.accept((Exception) cause);
                    return;
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                    failure.accept(error);
                    return;
                }
                success.accept(result);
            }
        };
        worker.execute();
        return worker;
    }
}
