package com.persianlearning.dal.factory;

public final class DAOFactoryProvider {

    private static AbstractDAOFactory factory = new MySQLDAOFactory();

    private DAOFactoryProvider() {
    }

    public static AbstractDAOFactory getFactory() {
        return factory;
    }
}
