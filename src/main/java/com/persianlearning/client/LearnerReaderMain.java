package com.persianlearning.client;

import com.persianlearning.presentation.view.AppTheme;
import com.persianlearning.presentation.view.LearnerChapterView;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Launches the distributed chapter reader independently of the desktop database wiring. */
public final class LearnerReaderMain {
    public static void main(String[] args) {
        try {
            ClientGateway gateway = new RmiClientGateway(ClientConfig.load());
            SwingUtilities.invokeLater(() -> {
                AppTheme.apply();
                LearnerChapterView reader = new LearnerChapterView();
                reader.setOnBack(() -> System.exit(0));
                reader.openRemoteLibrary(gateway);
            });
        } catch (Exception error) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, error.getMessage(),
                    "Client configuration", JOptionPane.ERROR_MESSAGE));
        }
    }
}
