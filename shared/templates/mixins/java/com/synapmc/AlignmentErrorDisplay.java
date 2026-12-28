package com.synapmc;

import @CORE_PACKAGE@.core.language.BaseWrappedException;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Preserve native clickable script locations while removing alignment implementation frames. */
public final class AlignmentErrorDisplay {
    private AlignmentErrorDisplay() {}
    public static BaseWrappedException<?> simplify(Throwable error,BaseWrappedException<?> wrapped) {
        if (!AlignmentException.causedByAlignment(error)) return wrapped;
        Set<BaseWrappedException<?>> seen=Collections.newSetFromMap(new IdentityHashMap<>());
        for (BaseWrappedException<?> entry=wrapped;entry!=null && seen.add(entry);entry=entry.next) {
            if (entry.location instanceof BaseWrappedException.GuestLocation guest && guest.file!=null)
                return new BaseWrappedException<>(entry.stackFrame,AlignmentException.MESSAGE,guest,null);
        }
        return new BaseWrappedException<>(error,AlignmentException.MESSAGE,wrapped==null ? null:wrapped.location,null);
    }
}
