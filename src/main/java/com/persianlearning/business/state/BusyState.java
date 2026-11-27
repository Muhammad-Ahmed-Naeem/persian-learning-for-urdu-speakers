package com.persianlearning.business.state;

public class BusyState extends ScreenState {

    @Override
    public boolean listEnabled() {
        return false;
    }

    @Override
    public boolean canGoBack() {
        return false;
    }
}
