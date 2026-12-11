package fram.filesystem;

/**
 * Tracks the total output size against the maximum size limit.
 *
 * @author Jason Leake
 */
public class OutputSizeBudget {

    private final long limitBytes;
    private long bytesUsed = 0;

    /**
     * Constructor
     *
     * @param limit maximum total output size in bytes, or null for no
     * limit
     */
    public OutputSizeBudget(Long limit) {
        if (limit == null) {
            // No limit specified, so use maxiumum possible
            limitBytes = Long.MAX_VALUE;
        }
        else {
            // Limit specified, so use it
            limitBytes = limit;
        }
    }

    /**
     * Record the size of a newly written output file
     *
     * @param fileSize size of file in bytes
     */
    public void record(long fileSize) {
        bytesUsed += fileSize;
    }

    /**
     * Has the size limit been reached?
     *
     * @return true if no more output files should be written
     */
    public boolean isExhausted() {
        return bytesUsed >= limitBytes;
    }

    @Override
    public String toString() {
        return String.format("%d bytes used of %d byte limit",
                bytesUsed, limitBytes);
    }
}
