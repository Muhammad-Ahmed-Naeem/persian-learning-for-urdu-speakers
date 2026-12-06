import com.persianlearning.client.ClientMain;
import com.persianlearning.contract.ContractVersion;
import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.dto.*;
import java.awt.*;
import java.lang.reflect.Proxy;
import java.net.ServerSocket;
import java.nio.file.*;
import java.rmi.Remote;
import java.rmi.registry.*;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.jar.JarFile;
import javax.swing.*;

/** Run in a fresh desktop JVM with only this probe and the runnable client JAR. */
public class ClientJarSmoke {
    private static final Set<String> reads = ConcurrentHashMap.newKeySet();
    private static final ChapterDTO chapter = new ChapterDTO("one", "Packaging smoke");

    private static Object reply(String method) {
        reads.add(method);
        switch (method) {
            case "getContractVersion": return ContractVersion.CURRENT;
            case "getAllChapters": case "getLearnerChapters": return Collections.singletonList(chapter);
            case "getLearnerChapter": return chapter;
            case "getSupportedComponents": return Arrays.asList(ComponentType.values());
            case "getConfiguredExerciseTypes": return Arrays.asList(ExerciseType.values());
            case "canAttemptExercise": return false;
            case "getLearnerChapterComponents": case "getConfiguredComponentDTOs": case "getStructureDTO":
                return Collections.singletonList(new ChapterComponentDTO("text", "one", ComponentType.PERSIAN_READING, 1, "Sample reading"));
            case "getGlossaryEntryDTOs": case "getLearnerChapterGlossary":
            case "getMcqQuestions": case "getMatchingQuestions": case "getSentenceCompletionQuestions":
            case "getTranslationQuestions": case "getPersianTypingQuestions": return Collections.emptyList();
            default: throw new AssertionError("Unexpected remote operation " + method);
        }
    }

    private static <T extends Component> T find(Component root, Class<T> type, Predicate<T> match) {
        if (type.isInstance(root) && match.test(type.cast(root))) return type.cast(root);
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                T result = find(child, type, match);
                if (result != null) return result;
            }
        }
        return null;
    }

    private static <T extends Component> T visible(Class<T> type, Predicate<T> match) {
        for (Window window : Window.getWindows()) {
            if (!window.isShowing()) continue;
            T result = find(window, type, c -> c.isShowing() && match.test(c));
            if (result != null) return result;
        }
        return null;
    }

    private static void until(String step, BooleanSupplier action) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(30);
        do {
            FutureTask<Boolean> task = new FutureTask<>(action::getAsBoolean);
            SwingUtilities.invokeLater(task);
            try {
                if (task.get(30, TimeUnit.SECONDS)) return;
            } catch (TimeoutException timeout) {
                for (Window w : Window.getWindows())
                    if (w.isShowing() && w instanceof Dialog)
                        System.err.println("Open dialog: " + ((Dialog) w).getTitle());
                throw new AssertionError("EDT timed out at " + step + ", remote calls: " + reads, timeout);
            }
            Thread.sleep(40);
        } while (System.nanoTime() < deadline);
        throw new AssertionError(step + " timed out. Remote calls: " + reads);
    }

    private static void selectTab(String name, int index, String read) throws Exception {
        until(name + "[" + index + "]", () -> {
            JTabbedPane tabs = visible(JTabbedPane.class, t -> name.equals(t.getName()));
            if (tabs == null || !SwingUtilities.getWindowAncestor(tabs).isEnabled() || !tabs.isEnabledAt(index)) return false;
            tabs.setSelectedIndex(index);
            return tabs.getSelectedIndex() == index;
        });
        until(read, () -> reads.contains(read));
    }

    private static void exercisePortal(boolean admin) throws Exception {
        ClientMain.main(new String[0]);
        String label = admin ? "Admin workspace" : "Learner portal";
        until(label, () -> {
            JButton button = visible(JButton.class, b -> label.equals(b.getText()));
            if (button == null) return false;
            button.doClick(0);
            return true;
        });
        until("select a loaded chapter", () -> {
            JList list = visible(JList.class, l -> l.getModel().getSize() == 1
                    && (!admin || "chapter.list".equals(l.getName())));
            if (list == null) return false;
            list.setSelectedIndex(0);
            return true;
        });
        if (admin) {
            String[] chapters = {"getAllChapters", "getStructureDTO", "getConfiguredComponentDTOs", "getGlossaryEntryDTOs", "getConfiguredExerciseTypes"};
            for (int i = 0; i < chapters.length; i++) selectTab("chapter.tabs", i, chapters[i]);
            String[] exercises = {"getConfiguredExerciseTypes", "getMcqQuestions", "getMatchingQuestions", "getSentenceCompletionQuestions", "getTranslationQuestions", "getPersianTypingQuestions"};
            for (int i = 0; i < exercises.length; i++) selectTab("exercises.tabs", i, exercises[i]);
        } else {
            until("chapter content and glossary", () -> reads.contains("getLearnerChapterComponents")
                    && reads.contains("getLearnerChapterGlossary") && reads.contains("canAttemptExercise"));
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 1 || !(args[0].equals("admin") || args[0].equals("learner"))) {
            throw new IllegalArgumentException("Specify admin or learner.");
        }
        Path artifact = Paths.get(ClientMain.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        try (JarFile jar = new JarFile(artifact.toFile())) {
            if (!ClientMain.class.getName().equals(jar.getManifest().getMainAttributes().getValue("Main-Class")))
                throw new AssertionError("Client entry point missing");
            jar.stream().forEach(entry -> {
                String name = entry.getName();
                if (name.startsWith("com/persianlearning/business/bo/") || name.startsWith("com/persianlearning/dal/")
                        || name.startsWith("com/persianlearning/business/evaluation/") || name.startsWith("com/persianlearning/server/")
                        || name.startsWith("com/mysql/") || name.startsWith("com/mongodb/")
                        || name.endsWith("config.properties") || name.endsWith("config.properties.example"))
                    throw new AssertionError("Server-only entry in client JAR: " + name);
            });
        }
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        RemoteBusinessFacade fixture = (RemoteBusinessFacade) Proxy.newProxyInstance(
                ClientJarSmoke.class.getClassLoader(), new Class<?>[]{RemoteBusinessFacade.class},
                (p, m, a) -> reply(m.getName()));
        Remote stub = UnicastRemoteObject.exportObject(fixture, 0);
        Path config = Files.createTempFile("portal-smoke", ".properties");
        try {
            registry.rebind("Smoke", stub);
            Files.write(config, Arrays.asList("rmi.registry.port=" + port, "rmi.service.name=Smoke"));
            System.setProperty("persian.client.config", config.toString());
            exercisePortal(args[0].equals("admin"));
            System.out.println("PASS " + args[0] + " " + reads);
        } finally {
            SwingUtilities.invokeAndWait(() -> { for (Window w : Window.getWindows()) w.dispose(); });
            UnicastRemoteObject.unexportObject(fixture, true);
            UnicastRemoteObject.unexportObject(registry, true);
            Files.deleteIfExists(config);
        }
    }
}
