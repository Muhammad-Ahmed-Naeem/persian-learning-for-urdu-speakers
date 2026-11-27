package com.persianlearning.business.state;

public class GlossaryLockedState extends ScreenState {

    @Override
    public boolean canReload() {
        return true;
    }
}
