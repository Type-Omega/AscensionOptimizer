package com.gtinfinityascension.ascopt.compat.ldlib;

import java.util.function.Supplier;

/**
 * One memo slot per sprite, invalidated by a global generation that moves when LDLib clears its metadata cache.
 * The value and its generation live in one immutable entry, so a reader never pairs a new generation with an old value.
 */
public final class SpriteMetaMemo {

    private static volatile int generation;

    private volatile Entry entry;

    public static void invalidateAll() {
        generation++;
    }

    @SuppressWarnings("unchecked")
    public <T> T get(Supplier<T> compute) {
        int gen = generation;
        Entry e = entry;
        if (e != null && e.generation == gen) return (T) e.value;
        T value = compute.get();
        entry = new Entry(value, gen);
        return value;
    }

    private record Entry(Object value, int generation) {}
}
