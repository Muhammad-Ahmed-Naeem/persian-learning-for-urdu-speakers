package com.persianlearning.client;

import com.persianlearning.presentation.view.AppTheme;
import com.persianlearning.presentation.view.ChapterView;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Launches the distributed administrator workspace independently of the desktop database wiring. */
public final class AdminWorkspaceMain {
    public static void main(String[] args) {
        try {
            ClientGateway gateway = new RmiClientGateway(ClientConfig.teacher());
            SwingUtilities.invokeLater(() -> {
                AppTheme.apply();
                ChapterView workspace = new ChapterView();
                workspace.setOnBack(() -> System.exit(0));
                workspace.openRemoteWorkspace(gateway);
            });
        } catch (Exception error) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, error.getMessage(),
                    "Client configuration", JOptionPane.ERROR_MESSAGE));
        }
    }
}
