package com.persianlearning.client;

import com.persianlearning.presentation.view.AppTheme;
import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Shared connection controls for the distributed Swing client. */
public final class ConnectionStatusPanel extends JPanel {
    private final JLabel label = new JLabel("Disconnected");
    private final JButton reconnect = new JButton("Reconnect");
    private final RemoteTaskRunner tasks;

    public ConnectionStatusPanel(ClientGateway gateway) {
        this(gateway, () -> {});
    }

    public ConnectionStatusPanel(ClientGateway gateway, Runnable connected) {
        this(gateway, connected, false);
    }

    public ConnectionStatusPanel(ClientGateway gateway, Runnable connected, boolean learner) {
        super(new FlowLayout(FlowLayout.LEADING, 8, 2));
        setOpaque(false);
        label.setForeground(AppTheme.TEXT_SECONDARY);
        label.setFont(AppTheme.FONT_SMALL);
        tasks = new RemoteTaskRunner(gateway, status -> {
            showStatus(status);
            if (learner) setVisible(status != RemoteTaskRunner.Status.CONNECTED);
            if (status == RemoteTaskRunner.Status.CONNECTED) connected.run();
        }, learner);
        add(label);
        reconnect.setName("connection.reconnect");
        add(reconnect);
        reconnect.addActionListener(event -> connect());
    }

    public void connect() {
        tasks.connect(error -> label.setText("Disconnected. " + error.getMessage()));
    }

    public RemoteTaskRunner getTasks() {
        return tasks;
    }

    private void showStatus(RemoteTaskRunner.Status status) {
        switch (status) {
            case CONNECTED: label.setText("Connected"); break;
            case CONNECTING: label.setText("Connecting…"); break;
            case DISCONNECTED: label.setText("Disconnected"); break;
        }
        reconnect.setVisible(status == RemoteTaskRunner.Status.DISCONNECTED);
        reconnect.setEnabled(status == RemoteTaskRunner.Status.DISCONNECTED);
    }
}
