package com.gtinfinityascension.ascopt.compat.ldlib;

import java.util.BitSet;

/** {@code BitSet.set(i, value)} that skips clearing a bit that is already clear. */
public final class DirtyBits {

    private DirtyBits() {}

    public static void set(BitSet bits, int index, boolean value) {
        if (value) {
            bits.set(index);
        } else if (bits.get(index)) {
            bits.clear(index);
        }
    }
}
