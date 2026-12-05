package com.persianlearning.client;

import com.persianlearning.presentation.view.LearnerChapterView;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Launches the distributed chapter reader independently of the desktop database wiring. */
public final class LearnerReaderMain {
    public static void main(String[] args) {
        try {
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load());
            SwingUtilities.invokeLater(() -> {
                LearnerChapterView reader = new LearnerChapterView();
                reader.setOnBack(() -> reader.setVisible(false));
                reader.openRemoteLibrary(gateway);
            });
        } catch (Exception error) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, error.getMessage(),
                    "Client configuration", JOptionPane.ERROR_MESSAGE));
        }
    }
}
