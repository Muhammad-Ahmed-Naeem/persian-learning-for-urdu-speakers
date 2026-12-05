package com.persianlearning.contract;

import static org.junit.jupiter.api.Assertions.*;

import java.io.Serializable;
import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.persianlearning.contract.mapper.CommandMapper;
import com.persianlearning.contract.mapper.DtoMapper;
import com.persianlearning.contract.mapper.ExercisePresentationMapper;
import com.persianlearning.contract.mapper.ResultMapper;
import com.persianlearning.contract.mapper.SubmissionMapper;

public class RemoteContractSignatureTest {

    private static final List<String> FORBIDDEN_PACKAGE_PREFIXES = Arrays.asList(
            "javax.swing.",
            "java.awt.",
            "java.sql.",
            "com.persianlearning.business.bo.",
            "com.persianlearning.business.evaluation.",
            "com.persianlearning.dal.",
            "com.persianlearning.presentation.",
            "com.persianlearning.patterns.observer."
    );

    @Test
    public void remoteBusinessFacadeExtendsRemoteAndAllMethodsDeclareRemoteException() {
        assertTrue(RemoteBusinessFacade.class.isInterface());
        assertTrue(Remote.class.isAssignableFrom(RemoteBusinessFacade.class));

        Method[] methods = RemoteBusinessFacade.class.getDeclaredMethods();
        assertTrue(methods.length > 0);

        for (Method method : methods) {
            boolean throwsRemote = false;
            for (Class<?> exType : method.getExceptionTypes()) {
                if (RemoteException.class.equals(exType)) {
                    throwsRemote = true;
                    break;
                }
            }
            assertTrue(throwsRemote,
                    "RemoteBusinessFacade." + method.getName() + " must declare RemoteException");

            assertAllowedContractType(method.getGenericReturnType(), method.getName() + " return type");
            for (Type paramType : method.getGenericParameterTypes()) {
                assertAllowedContractType(paramType, method.getName() + " parameter");
            }
        }
    }

    @Test
    public void contractVersionAndExceptionsDoNotLeakServerOrUiDependencies() {
        List<Class<?>> contractTypes = Arrays.<Class<?>>asList(
                ContractVersion.class,
                RemoteAccessException.class,
                ConcurrencyConflictException.class,
                RemoteServiceException.class,
                DtoMapper.class,
                CommandMapper.class,
                ExercisePresentationMapper.class,
                SubmissionMapper.class,
                ResultMapper.class
        );
        for (Class<?> type : contractTypes) {
            if (!type.isInterface()) {
                assertTrue(Serializable.class.isAssignableFrom(type),
                        type.getSimpleName() + " must be Serializable");
            }
            for (Method method : type.getDeclaredMethods()) {
                if ("equals".equals(method.getName())) {
                    continue;
                }
                assertAllowedContractType(method.getGenericReturnType(), type.getSimpleName() + "." + method.getName(), false);
                for (Type param : method.getGenericParameterTypes()) {
                    assertAllowedContractType(param, type.getSimpleName() + "." + method.getName(), false);
                }
            }
        }
    }

    private void assertAllowedContractType(Type type, String location) {
        assertAllowedContractType(type, location, true);
    }

    private void assertAllowedContractType(Type type, String location, boolean requireSerializable) {
        if (type instanceof ParameterizedType) {
            ParameterizedType pt = (ParameterizedType) type;
            assertAllowedContractType(pt.getRawType(), location, requireSerializable);
            for (Type arg : pt.getActualTypeArguments()) {
                assertAllowedContractType(arg, location, requireSerializable);
            }
            return;
        }
        if (!(type instanceof Class<?>)) {
            return;
        }
        Class<?> clazz = (Class<?>) type;
        if (clazz.isPrimitive() || clazz == Void.TYPE) {
            return;
        }
        String name = clazz.getName();
        for (String forbidden : FORBIDDEN_PACKAGE_PREFIXES) {
            assertFalse(name.startsWith(forbidden),
                    "Forbidden dependency '" + name + "' in contract at " + location);
        }
        if (requireSerializable && clazz != List.class && !clazz.isEnum()) {
            assertTrue(Serializable.class.isAssignableFrom(clazz),
                    "Contract type '" + name + "' at " + location + " must be Serializable");
        }
    }
}
