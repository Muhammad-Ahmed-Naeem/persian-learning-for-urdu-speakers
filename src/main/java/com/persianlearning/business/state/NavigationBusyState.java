package com.persianlearning.business.state;

public class NavigationBusyState extends ScreenState {

    @Override
    public boolean canReload() {
        return false;
    }

    @Override
    public boolean canCancel() {
        return false;
    }

    @Override
    public boolean canGoBack() {
        return true;
    }
}
