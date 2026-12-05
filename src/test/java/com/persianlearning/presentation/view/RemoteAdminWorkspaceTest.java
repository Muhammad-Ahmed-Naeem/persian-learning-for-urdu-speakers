package com.persianlearning.presentation.view;

import com.persianlearning.business.facade.BusinessFacade;
import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.client.ClientConfig;
import com.persianlearning.client.RmiClientGateway;
import com.persianlearning.dto.*;
import com.persianlearning.server.BusinessFacadeRmiService;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.registry.*;
import java.rmi.server.UnicastRemoteObject;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import javax.swing.*;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static com.persianlearning.presentation.view.NavigationTestSupport.*;
import static org.junit.jupiter.api.Assertions.*;

class RemoteAdminWorkspaceTest {
    @TempDir Path directory;
    private final AtomicInteger reads = new AtomicInteger();
    private final AtomicInteger writes = new AtomicInteger();
    private JPanel panel;

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2, 3})
    void rejectedSaveKeepsDraftAndAcceptedSaveRefreshesOnce(int tab) throws Exception {
        BusinessFacade facade = new BusinessFacade(null, null, null, null) {
            ValidationResult save() {
                int call = writes.incrementAndGet();
                if (call == 1) return ValidationResult.error("draft", "Rejected draft");
                if (call == 2) throw new com.persianlearning.contract.ConcurrencyConflictException("Newer revision");
                return ValidationResult.ok();
            }
            public List<ChapterDTO> getAllChapters() {
                if (tab == 0) reads.incrementAndGet();
                return Collections.singletonList(new ChapterDTO("a", "Chapter A"));
            }
            public ValidationResult createChapter(String title) { return save(); }
            public List<ComponentType> getSupportedComponents() { return Arrays.asList(ComponentType.values()); }
            public List<ChapterComponentDTO> getStructureDTO(String id) {
                reads.incrementAndGet();
                return Collections.emptyList();
            }
            public ValidationResult configureStructure(String id, List<ComponentType> types) { return save(); }
            public List<ChapterComponentDTO> getConfiguredComponentDTOs(String id) {
                reads.incrementAndGet();
                return Collections.singletonList(new ChapterComponentDTO("c", id, ComponentType.PERSIAN_READING, 0, "old"));
            }
            public ValidationResult saveContent(String id, String draft) { return save(); }
            public List<GlossaryEntryDTO> getGlossaryEntryDTOs(String id) {
                reads.incrementAndGet();
                return Collections.emptyList();
            }
            public ValidationResult addGlossaryEntry(String id, String word, String meaning) { return save(); }
        };
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(facade, 0, false);
        ChapterView view = onEdt(ChapterView::new);
        try {
            registry.rebind("AdminTest", service);
            Path config = directory.resolve("client.properties");
            Files.write(config, Arrays.asList("rmi.registry.port=" + port, "rmi.service.name=AdminTest"));
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load(config));
            onEdt(() -> {
                panel = view.getChapterPanel();
                view.openRemoteWorkspace(gateway);
                return null;
            });
            await(() -> list("chapter.list").getModel().getSize() == 1);
            onEdt(() -> {
                if (tab > 0) {
                    list("chapter.list").setSelectedIndex(0);
                    named(panel, "chapter.tabs", JTabbedPane.class).setSelectedIndex(tab);
                }
                return null;
            });
            String[] buttons = {"chapter.create", "structure.save", "content.save", "glossary.add"};
            switch (tab) {
                case 0: onEdt(() -> { field("chapter.title").setText("Draft title"); return null; }); break;
                case 1:
                    await(() -> list("structure.available").getModel().getSize() > 0
                            && button("structure.save").isEnabled());
                    onEdt(() -> { list("structure.available").setSelectedIndex(0); return null; });
                    click(panel, "structure.add");
                    break;
                case 2:
                    await(() -> list("content.componentList").getModel().getSize() == 1);
                    onEdt(() -> {
                        list("content.componentList").setSelectedIndex(0);
                        named(panel, "content.editor", JTextArea.class).setText("Draft content");
                        return null;
                    });
                    break;
                case 3:
                    await(() -> reads.get() == 1 && button("glossary.add").isEnabled());
                    onEdt(() -> {
                        field("glossary.word").setText("word");
                        field("glossary.meaning").setText("meaning");
                        return null;
                    });
                    break;
            }
            click(panel, buttons[tab]);
            await(() -> "Rejected draft".equals(status()));
            assertEquals(1, reads.get(), "A rejection must not refresh the editor");
            onEdt(() -> {
                switch (tab) {
                    case 0: assertEquals("Draft title", field("chapter.title").getText()); break;
                    case 1: assertEquals(2, list("structure.selected").getModel().getSize()); break;
                    case 2: assertEquals("Draft content", named(panel, "content.editor", JTextArea.class).getText()); break;
                    case 3:
                        assertEquals("word", field("glossary.word").getText());
                        assertEquals("meaning", field("glossary.meaning").getText());
                        break;
                }
                return null;
            });
            click(panel, buttons[tab]);
            await(() -> status().contains("Review the refreshed data"));
            assertEquals(2, reads.get());
            assertEquals(2, writes.get());
            onEdt(() -> {
                switch (tab) {
                    case 0: assertEquals("Draft title", field("chapter.title").getText()); break;
                    case 1: assertEquals(2, list("structure.selected").getModel().getSize()); break;
                    case 2: assertEquals("Draft content", named(panel, "content.editor", JTextArea.class).getText()); break;
                    case 3: assertEquals("meaning", field("glossary.meaning").getText()); break;
                }
                return null;
            });
            click(panel, buttons[tab]);
            await(() -> "Changes saved.".equals(status()));
            assertEquals(3, reads.get(), "Initial load, conflict refresh and confirmed save refresh");
            assertEquals(3, writes.get());
        } finally {
            onEdt(() -> { view.setVisible(false); return null; });
            UnicastRemoteObject.unexportObject(service, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }
    }

    @org.junit.jupiter.api.Test
    void failedChapterReadsKeepCachedListAndRetryNeverRepeatsRename() throws Exception {
        BusinessFacade facade = new BusinessFacade(null, null, null, null) {
            private String title = "Before";
            private int version = 1;
            @Override public List<ChapterDTO> getAllChapters() {
                int read = reads.incrementAndGet();
                if (read == 1 || read == 3 || read == 4) {
                    throw new com.persianlearning.dal.exception.DataAccessException("Read failed", null);
                }
                return Collections.singletonList(new ChapterDTO("a", title, version));
            }
            @Override public ValidationResult renameChapter(String id, String draft, int expectedVersion) {
                writes.incrementAndGet();
                if (expectedVersion != version) {
                    throw new com.persianlearning.contract.ConcurrencyConflictException(
                            "title", "Chapter", id, expectedVersion, version, "Old chapter revision");
                }
                version++;
                title = draft;
                return ValidationResult.ok();
            }
        };
        int port;
        try (ServerSocket socket = new ServerSocket(0)) { port = socket.getLocalPort(); }
        Registry registry = LocateRegistry.createRegistry(port);
        BusinessFacadeRmiService service = new BusinessFacadeRmiService(facade, 0, false);
        ChapterView view = onEdt(ChapterView::new);
        try {
            registry.rebind("AdminTest", service);
            Path config = directory.resolve("client.properties");
            Files.write(config, Arrays.asList("rmi.registry.port=" + port, "rmi.service.name=AdminTest"));
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load(config));
            onEdt(() -> {
                panel = view.getChapterPanel();
                view.openRemoteWorkspace(gateway);
                return null;
            });
            await(() -> "Chapters unavailable".equals(listHeading()));
            assertTrue(onEdt(() -> button("chapter.refresh").isVisible()));
            click(panel, "chapter.refresh");
            await(() -> list("chapter.list").getModel().getSize() == 1);
            onEdt(() -> {
                list("chapter.list").setSelectedIndex(0);
                field("chapter.title").setText("After");
                return null;
            });
            click(panel, "chapter.rename");
            await(() -> status().startsWith("Saved, but refresh failed."));
            assertEquals("Chapters (possibly out of date)", onEdt(this::listHeading));
            click(panel, "chapter.refresh");
            await(() -> status().startsWith("Could not load chapters."));
            assertEquals("Before", onEdt(() -> list("chapter.list").getSelectedValue()));
            assertEquals("After", onEdt(() -> field("chapter.title").getText()));
            onEdt(() -> { field("chapter.title").setText("Next draft"); return null; });
            click(panel, "chapter.refresh");
            await(() -> "After".equals(list("chapter.list").getSelectedValue()));
            assertEquals("All chapters", onEdt(this::listHeading));
            assertEquals("Next draft", onEdt(() -> field("chapter.title").getText()));
            assertEquals(5, reads.get());
            assertEquals(1, writes.get());
            // Refreshing the displayed list must not silently rebase the retained draft.
            click(panel, "chapter.rename");
            await(() -> status().contains("Review the refreshed data"));
            assertEquals("Next draft", onEdt(() -> field("chapter.title").getText()));
            assertEquals("After", onEdt(() -> list("chapter.list").getSelectedValue()));
            assertEquals(2, writes.get());
            click(panel, "chapter.rename");
            await(() -> "Next draft".equals(list("chapter.list").getSelectedValue()));
            assertEquals(3, writes.get());
        } finally {
            onEdt(() -> { view.setVisible(false); return null; });
            UnicastRemoteObject.unexportObject(service, true);
            UnicastRemoteObject.unexportObject(registry, true);
        }
    }

    private String listHeading() { return named(panel, "chapter.listHeading", JLabel.class).getText(); }

    private JTextField field(String name) { return named(panel, name, JTextField.class); }
    private JList<?> list(String name) { return named(panel, name, JList.class); }
    private JButton button(String name) { return named(panel, name, JButton.class); }
    private String status() { return named(panel, "admin.remoteStatus", JLabel.class).getText(); }

    private void await(BooleanSupplier ready) throws Exception {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (System.nanoTime() < end) {
            if (onEdt(ready::getAsBoolean)) return;
            Thread.sleep(15);
        }
        fail("Timed out waiting for admin workspace. Status: " + onEdt(this::status));
    }
}
