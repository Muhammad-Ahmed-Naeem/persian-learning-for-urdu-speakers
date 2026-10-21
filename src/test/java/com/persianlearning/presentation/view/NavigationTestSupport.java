package com.persianlearning.presentation.view;

import javax.swing.JButton;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

final class NavigationTestSupport {
    private NavigationTestSupport() {
    }

    static <T> T onEdt(Callable<T> action) throws Exception {
        FutureTask<T> task = new FutureTask<>(action);
        if (SwingUtilities.isEventDispatchThread()) 
        { task.run(); }
        else 
        { SwingUtilities.invokeAndWait(task); }
        return task.get();
    }

    static <T extends Component> T named(Component root, String name, Class<T> type) {
        Component found = find(root, name);
        if (found == null) 
        { throw new AssertionError("Missing UI control: " + name); }
        return type.cast(found);
    }

    static void click(Container root, String name) throws Exception {
        onEdt(() -> { named(root, name, JButton.class).doClick(0); return null; });
    }

    static void awaitEditor(ChapterStructureView view) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (!onEdt(() -> named(view.getEditorPanel(), "structure.cancel", JButton.class).isEnabled())) {
            if (System.nanoTime() > deadline)
            { throw new AssertionError("Structure editor worker did not finish"); }
            Thread.sleep(10);
        }
    }

    static void awaitSelection(ChapterStructureSelectionView view) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        while (!onEdt(() -> named(view.getSelectionPanel(), "selection.refresh", JButton.class).isEnabled())) {
            if (System.nanoTime() > deadline) { throw new AssertionError("Chapter selection worker did not finish"); }
            Thread.sleep(10);
        }
    }

    private static Component find(Component root, String name) {
        if (name.equals(root.getName())) { return root; }
        if (root instanceof Container) {
            for (Component child : ((Container) root).getComponents()) {
                Component found = find(child, name);
                if (found != null) { return found; }
            }
        }
        return null;
    }
}
