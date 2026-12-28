package com.synapmc;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Marks invalid alignment input so the script logger can retain only its guest location. */
public final class AlignmentException extends IllegalArgumentException {
    public static final String MESSAGE="§dFailed to align object to parent, check if alignment is valid.";
    public AlignmentException() { super(MESSAGE); }

    public static boolean causedByAlignment(Throwable error) {
        Set<Throwable> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        while (error!=null && seen.add(error)) {
            if (error instanceof AlignmentException) return true;
            // Graal's host exception is exposed separately from Throwable.getCause().
            if (error.getClass().getName().equals("org.graalvm.polyglot.PolyglotException")) {
                try {
                    if (Boolean.TRUE.equals(error.getClass().getMethod("isHostException").invoke(error))) {
                        Object host=error.getClass().getMethod("asHostException").invoke(error);
                        if (host instanceof Throwable throwable && !seen.contains(throwable)) { error=throwable; continue; }
                    }
                } catch (ReflectiveOperationException ignored) { /* Keep the normal cause chain. */ }
            }
            error=error.getCause();
        }
        return false;
    }
}
