package com.persianlearning.presentation.view;

import com.persianlearning.business.validation.ValidationResult;
import com.persianlearning.client.RemoteTaskRunner;
import com.persianlearning.client.RemoteTaskRunner.Operation;
import com.persianlearning.dto.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** Runs one admin interaction at a time and only reloads acknowledged changes. */
final class RemoteAdminSession {
    private final RemoteTaskRunner tasks;
    private final Consumer<Boolean> lock;
    private final BiConsumer<String, Boolean> status;
    private boolean busy;

    RemoteAdminSession(RemoteTaskRunner tasks, Consumer<Boolean> lock, Consumer<String> status) {
        this(tasks, lock, (message, error) -> status.accept(message));
    }

    RemoteAdminSession(RemoteTaskRunner tasks, Consumer<Boolean> lock, BiConsumer<String, Boolean> status) {
        this.tasks = tasks;
        this.lock = lock;
        this.status = status;
    }

    private void setBusy(boolean value) {
        busy = value;
        lock.accept(value);
    }

    <T> void read(Operation<T> query, Consumer<T> display) {
        read(query, display, message -> status.accept(message, true));
    }

    <T> void read(Operation<T> query, Consumer<T> display, Consumer<String> failure) {
        if (busy) return;
        setBusy(true);
        tasks.read(query, rows -> {
            setBusy(false);
            display.accept(rows);
        }, error -> {
            setBusy(false);
            failure.accept(RemoteTaskRunner.failureMessage(error));
        });
    }

    <T> void save(Operation<ValidationResult> command, Operation<T> query, Consumer<T> display,
                  Consumer<String> refreshFailed, Consumer<T> displayConflict) {
        save(command, query, display, refreshFailed, displayConflict,
                result -> status.accept(result.getMessage(), true));
    }

    <T> void save(Operation<ValidationResult> command, Operation<T> query, Consumer<T> display,
                  Consumer<String> refreshFailed, Consumer<T> displayConflict,
                  Consumer<ValidationResult> rejected) {
        if (busy) return;
        setBusy(true);
        status.accept("Saving…", false);
        tasks.write(command, result -> {
            setBusy(false);
            if (result == null) {
                status.accept("The server did not confirm the change. Refresh before trying again.", true);
                return;
            }
            if (!result.isValid()) {
                rejected.accept(result);
                return;
            }
            read(query, rows -> {
                display.accept(rows);
                status.accept("Changes saved.", false);
            }, message -> {
                status.accept("Saved, but refresh failed. Displayed data may be out of date. " + message, true);
                if (refreshFailed != null) refreshFailed.accept(message);
            });
        }, error -> {
            setBusy(false);
            String message = RemoteTaskRunner.failureMessage(error);
            if (error instanceof com.persianlearning.contract.ConcurrencyConflictException) {
                read(query, rows -> {
                    displayConflict.accept(rows);
                    status.accept(message + " Review the refreshed data before saving again.", true);
                }, reason -> {
                    if (refreshFailed != null) refreshFailed.accept(reason);
                    status.accept(message + " Refresh failed. Displayed data may be out of date. " + reason, true);
                });
            } else {
                status.accept(message, true);
            }
        });
    }

    static List<ChapterComponent> components(List<ChapterComponentDTO> rows) {
        List<ChapterComponent> result = new ArrayList<>();
        for (ChapterComponentDTO row : rows) {
            result.add(new ChapterComponent(row.getComponentId(), row.getChapterId(), row.getType(),
                    row.getOrderIndex(), row.getContent()));
        }
        return result;
    }

    static List<GlossaryEntry> entries(List<GlossaryEntryDTO> rows) {
        List<GlossaryEntry> result = new ArrayList<>();
        for (GlossaryEntryDTO row : rows) {
            result.add(new GlossaryEntry(row.getEntryId(), row.getChapterId(),
                    row.getPersianWord(), row.getUrduMeaning()));
        }
        return result;
    }
}
