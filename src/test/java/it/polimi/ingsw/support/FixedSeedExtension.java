package it.polimi.ingsw.support;

import it.polimi.ingsw.utils.Rng;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;

/**
 * Restarts the shared generator before every test.
 * <p>
 * Fixing the seed once at JVM start is not enough: the tests draw from one sequence, so where a
 * test lands in it depends on which tests ran before. That is how
 * {@code PiratesStateTest.setProtect} could pass on its own and fail inside the suite. Reseeding
 * per test makes each one start from the same place whatever the order.
 */
public class FixedSeedExtension implements BeforeEachCallback {
    /** The date of the last commit of the exam submission; any fixed number would do. */
    private static final long SEED = 20250830L;

    @Override
    public void beforeEach(ExtensionContext context) {
        Rng.seed(SEED);
    }
}
