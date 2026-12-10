package com.persianlearning.contract;

import java.io.IOException;
import java.io.Serializable;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.server.RMIClientSocketFactory;
import java.rmi.server.RMIServerSocketFactory;

/** Both ends of teacher RMI connections use loopback, even when learner stubs advertise a LAN hostname. */
public final class TeacherEndpoint implements RMIClientSocketFactory, RMIServerSocketFactory, Serializable {
    private static final long serialVersionUID = 1L;
    public static final String NAME = "PersianLearningTeacher";

    public static int registryPort() {
        int port = Integer.parseInt(System.getProperty("persian.teacher.registry.port", "1101"));
        if (port < 1 || port > 65535) throw new IllegalArgumentException("Invalid teacher registry port.");
        return port;
    }

    public Socket createSocket(String host, int port) throws IOException {
        return new Socket(InetAddress.getLoopbackAddress(), port);
    }

    public ServerSocket createServerSocket(int port) throws IOException {
        return new ServerSocket(port, 50, InetAddress.getLoopbackAddress());
    }

    @Override public boolean equals(Object other) { return other instanceof TeacherEndpoint; }
    @Override public int hashCode() { return TeacherEndpoint.class.getName().hashCode(); }
}
