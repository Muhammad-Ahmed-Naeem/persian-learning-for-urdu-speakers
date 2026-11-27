package com.persianlearning.dal.factory;

public abstract class AbstractDAOFactory implements IDAOFactory {

    public static IDAOFactory getInstance() {
        return DAOFactoryProvider.getFactory();
    }
}
