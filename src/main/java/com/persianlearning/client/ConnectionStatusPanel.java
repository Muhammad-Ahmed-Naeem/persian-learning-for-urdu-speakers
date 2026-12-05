package com.persianlearning.client;

import java.awt.FlowLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;

/** Shared connection controls for the distributed Swing client. */
public final class ConnectionStatusPanel extends JPanel {
    private final JLabel label = new JLabel("Disconnected");
    private final JButton reconnect = new JButton("Reconnect");
    private final RemoteTaskRunner tasks;

    public ConnectionStatusPanel(RmiClientGateway gateway) {
        this(gateway, () -> {});
    }

    public ConnectionStatusPanel(RmiClientGateway gateway, Runnable connected) {
        super(new FlowLayout(FlowLayout.LEADING));
        tasks = new RemoteTaskRunner(gateway, status -> {
            showStatus(status);
            if (status == RemoteTaskRunner.Status.CONNECTED) connected.run();
        });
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
        reconnect.setEnabled(status == RemoteTaskRunner.Status.DISCONNECTED);
    }
}
