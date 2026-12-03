package cn.paperfly.workbench;

import android.annotation.SuppressLint;

import java.lang.reflect.Method;

/** WindowOrganizer operations used to pause and hand off service-owned tasks. */
@SuppressLint({"PrivateApi", "BlockedPrivateApi"})
final class LiveTaskTransaction {
    private final Class<?> transactionType;
    private final Object organizer;
    private final Method hidden, focusable, reorder, apply;

    LiveTaskTransaction() throws ReflectiveOperationException {
        Class<?> tokenType = Class.forName("android.window.WindowContainerToken");
        transactionType = Class.forName("android.window.WindowContainerTransaction");
        Class<?> organizerType = Class.forName("android.window.WindowOrganizer");
        organizer = organizerType.getConstructor().newInstance();
        hidden = transactionType.getMethod("setHidden", tokenType, boolean.class);
        focusable = optionalMethod("setFocusable", tokenType);
        reorder = optionalMethod("reorder", tokenType);
        apply = organizerType.getMethod("applyTransaction", transactionType);
    }

    private Method optionalMethod(String name, Class<?> tokenType) {
        try {
            return transactionType.getMethod(name, tokenType, boolean.class);
        } catch (NoSuchMethodException unavailable) {
            return null;
        }
    }

    Object create() throws ReflectiveOperationException { return transactionType.getConstructor().newInstance(); }
    boolean canReorder() { return reorder != null; }

    void setHidden(Object transaction, Object token, boolean value) throws ReflectiveOperationException {
        hidden.invoke(transaction, token, value);
    }

    void setFocusableIfSupported(Object transaction, Object token, boolean value) throws ReflectiveOperationException {
        if (focusable != null) focusable.invoke(transaction, token, value);
    }

    void putBehind(Object transaction, Object token) throws ReflectiveOperationException {
        reorder.invoke(transaction, token, false);
    }

    void apply(Object transaction) throws ReflectiveOperationException { apply.invoke(organizer, transaction); }
}
