package tools.maran.extendedtable.data;

import java.util.Random;

/// Seed of the random tests. A failing seed is part of the failure message and replayed with `-Dtest.seed=<seed>`.
///
/// @author Marius Hanl
public final class RandomSeed {

    private RandomSeed() {
    }

    public static long next() {
        return Long.getLong("test.seed", new Random().nextLong());
    }
}
