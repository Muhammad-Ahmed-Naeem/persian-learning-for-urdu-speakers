package com.persianlearning.business.state;

public class NavigationReadyState extends ScreenState {

    @Override
    public boolean canReload() {
        return true;
    }

    @Override
    public boolean canCancel() {
        return true;
    }
}
