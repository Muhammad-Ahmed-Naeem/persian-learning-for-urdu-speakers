package com.persianlearning.client;

import com.persianlearning.presentation.view.ChapterView;
import com.persianlearning.presentation.view.LearnerChapterView;
import com.persianlearning.presentation.view.RoleSelectionView;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/** Entry point for the classroom Swing client. Both portals use the configured RMI server. */
public final class ClientMain {
    public static void main(String[] args) {
        try {
            RmiClientGateway gateway = new RmiClientGateway(ClientConfig.load());
            SwingUtilities.invokeLater(() -> open(gateway));
        } catch (Exception error) {
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null, error.getMessage(),
                    "Client configuration", JOptionPane.ERROR_MESSAGE));
        }
    }

    private static void open(RmiClientGateway gateway) {
        RoleSelectionView portals = new RoleSelectionView();
        ChapterView admin = new ChapterView();
        LearnerChapterView learner = new LearnerChapterView();
        admin.setOnBack(portals::showView);
        learner.setOnBack(portals::showView);
        portals.setOnOpenAdmin(() -> admin.openRemoteWorkspace(gateway));
        portals.setOnOpenLearner(() -> learner.openRemoteLibrary(gateway));
        portals.showView();
    }
}
