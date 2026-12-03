package com.mojahid.to_let.util;

import androidx.annotation.Nullable;

/**
 * Wrapper for one-time LiveData events (navigation, snackbars, dialogs).
 */
public class Event<T> {

    private final T content;
    private boolean hasBeenHandled = false;

    public Event(T content) {
        this.content = content;
    }

    @Nullable
    public T getContentIfNotHandled() {
        if (hasBeenHandled) {
            return null;
        }
        hasBeenHandled = true;
        return content;
    }

    public T peekContent() {
        return content;
    }
}
