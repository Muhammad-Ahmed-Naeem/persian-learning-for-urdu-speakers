package com.persianlearning.server;

import com.persianlearning.contract.RemoteBusinessFacade;
import com.persianlearning.contract.RemoteLearnerFacade;
import com.persianlearning.contract.TeacherEndpoint;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.rmi.NotBoundException;
import java.rmi.Remote;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoleEndpointTest {
    @Test
    void productionServerExportsSeparateStudentAndLocalTeacherServices() throws Exception {
        String previousPort = System.getProperty("persian.teacher.registry.port");
        String previousHost = System.getProperty("java.rmi.server.hostname");
        int studentPort;
        int teacherPort;
        TeacherEndpoint sockets = new TeacherEndpoint();
        try (ServerSocket student = new ServerSocket(0);
             ServerSocket teacher = sockets.createServerSocket(0)) {
            studentPort = student.getLocalPort();
            teacherPort = teacher.getLocalPort();
            assertTrue(teacher.getInetAddress().isLoopbackAddress());
        }
        System.setProperty("persian.teacher.registry.port", String.valueOf(teacherPort));
        ServerMain server = new ServerMain(new ServerConfig("localhost", studentPort, 0, "Lessons"));
        try {
            server.start();
            Registry students = LocateRegistry.getRegistry("localhost", studentPort);
            Remote lessons = students.lookup("Lessons");
            assertInstanceOf(RemoteLearnerFacade.class, lessons);
            assertFalse(lessons instanceof RemoteBusinessFacade);
            assertThrows(NotBoundException.class, () -> students.lookup(TeacherEndpoint.NAME));

            Registry teachers = LocateRegistry.getRegistry(InetAddress.getLoopbackAddress().getHostAddress(), teacherPort);
            RemoteBusinessFacade authoring = (RemoteBusinessFacade) teachers.lookup(TeacherEndpoint.NAME);
            assertEquals(authoring.getContractVersion(), ((RemoteLearnerFacade) lessons).getContractVersion());
        } finally {
            server.stop();
            restore("persian.teacher.registry.port", previousPort);
            restore("java.rmi.server.hostname", previousHost);
        }
    }

    private static void restore(String name, String value) {
        if (value == null) System.clearProperty(name);
        else System.setProperty(name, value);
    }
}
