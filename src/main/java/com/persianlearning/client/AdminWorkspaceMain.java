package com.persianlearning.client;

import com.persianlearning.presentation.view.ChapterView;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Launches the distributed administrator workspace independently of the desktop database wiring. */
public final class AdminWorkspaceMain {
    public static void main(String[] args) {
        try {
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load());
            SwingUtilities.invokeLater(() -> {
                ChapterView workspace = new ChapterView();
                workspace.setOnBack(() -> workspace.setVisible(false));
                workspace.openRemoteWorkspace(gateway);
            });
        } catch (Exception error) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, error.getMessage(),
                    "Client configuration", JOptionPane.ERROR_MESSAGE));
        }
    }
}
