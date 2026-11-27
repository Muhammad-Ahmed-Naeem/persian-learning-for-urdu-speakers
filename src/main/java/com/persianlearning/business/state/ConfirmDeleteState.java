package com.persianlearning.business.state;

public class ConfirmDeleteState extends ScreenState {

    @Override
    public boolean canConfirm() {
        return true;
    }

    @Override
    public boolean canCancel() {
        return true;
    }

    @Override
    public boolean listEnabled() {
        return false;
    }
}
