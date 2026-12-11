
import fram.Cache;
import fram.CheckProgramNeedsRunning;
import fram.Fram;
import fram.CmdLineOptions;
import fram.rotation.RotationCounter;
import java.io.File;
import java.io.IOException;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import org.junit.After;
import org.junit.AfterClass;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

/**
 * Test basic operation
 *
 * @author Jason Leake
 */
public class FramTest {

    private final String inputDirectory;
    private final String outputDirectory;
    private boolean testHasBeenRun = false;

    public FramTest() {
        inputDirectory = System.getProperty("user.dir") + File.separator
                + "test_data" + File.separator + "testInput";
        outputDirectory = System.getProperty("user.dir") + File.separator
                + "test_data" + File.separator + "testOutput";
    }

    @BeforeClass
    public static void setUpClass() {
    }

    @AfterClass
    public static void tearDownClass() {
    }

    @Before
    public void setUp() {
        var outputDir = new File(outputDirectory);
        if (outputDir.exists()) {
            delete(outputDir);
        }
        assertTrue(String.format("Create %s", outputDir.getAbsolutePath()),
                outputDir.mkdirs());

        if (testHasBeenRun) {
            assertTrue("Delete output directory", delete(outputDir));

            var runDirectory = System.getProperty("user.dir");
            var copyList = new File(runDirectory, "copy_list.txt");
            var exclusionList = new File(runDirectory, "exclusion_list.txt");
            assertTrue("delete copy list - " + copyList.getAbsolutePath(),
                    copyList.delete());
            assertTrue("delete exclusion list - " + exclusionList.getAbsolutePath(),
                    exclusionList.delete());

            var cacheDirectory = new File("framcache");
            assertTrue("cache directory", delete(cacheDirectory));
        }
    }

    @After
    public void tearDown() {

    }

    /**
     * Delete a file or directory
     *
     * @param fileToDelete file (or directory) to delete
     * @return true if successful, false if not
     */
    boolean delete(File fileToDelete) {
        if (fileToDelete.isDirectory()) {
            for (var file : fileToDelete.listFiles()) {
                if (!delete(file)) {
                    return false;
                }
            }
        }
        if (!fileToDelete.delete()) {
            System.out.println("Failed to delete file: " + fileToDelete);
            return false;
        }
        return true;
    }

    /**
     * Run the main method of the program
     *
     * @param args arguments to pass to method
     * @param expectedFilesIn set of expected files, or null if the default set
     * of 10 is expected
     */
    private void run(String[] args, Set<String> expectedFilesIn) {
        try {
            assertTrue("Run program", new Fram().runProgram(args));
            var outputDir = new File(outputDirectory);
            // Check that the newly created directory exists
            var createdDir = new File(outputDir, "000000");
            assertTrue(String.format("%s created", createdDir.getAbsolutePath()),
                    createdDir.exists());
            assertTrue(String.format("%s is a directory", createdDir.getAbsolutePath()),
                    createdDir.isDirectory());
            File[] listOfFiles = createdDir.listFiles();

            // Check all of the expected output files are present.
            Set<String> expectedFiles;
            if (expectedFilesIn == null) {
                expectedFiles = new HashSet<>();
                for (var index = 0; index < 10; index++) {
                    expectedFiles.add(String.format("%06d.jpg", index));
                }
            } else {
                expectedFiles = new HashSet<>(expectedFilesIn);
            }

            for (var file : listOfFiles) {
                if (file.isFile()) {
                    assertTrue(String.format("%s exists", file.getName()),
                            expectedFiles.contains(file.getName()));
                    expectedFiles.remove(file.getName());
                }
            }
            assertTrue("No missing files", expectedFiles.isEmpty());

            // Now remove the output files next time we run a test
            testHasBeenRun = true;
        } catch (Exception ex) {
            assertTrue(ex.getLocalizedMessage(), false);
        }
    }

    /**
     * check the rotations are as expected
     *
     * @param counts array of expected rotation for each orientation change
     */
    private void checkRotations(int[] counts) {
        var actualRotations = RotationCounter.getRotationCounts();
        var expectedRotations = RotationCounter.makeRotationCounts(counts);
        if (!actualRotations.equals(expectedRotations)) {
            System.out.println("Actual: " + actualRotations);
            System.out.println("Expected: " + expectedRotations);
        }
        System.out.flush();
        assertTrue("Rotations as expected", actualRotations.equals(expectedRotations));

    }

    /**
     * Print title of test in slightly fancy style
     *
     * @param title title of test
     */
    private void announce(String title) {
        System.out.println();
        System.out.println();
        for (var count = 0; count < title.length(); count++) {
            System.out.print("-");
        }
        System.out.println();
        System.out.println(title);
        for (var count = 0; count < title.length(); count++) {
            System.out.print("-");

        }
        System.out.println();
    }

    /**
     * Print minor announcement in slightly fancy style
     *
     * @param title title of test
     */
    private void subAnnounce(String title) {
        System.out.println();
        System.out.println(title);
        for (int count = 0; count < title.length(); count++) {
            System.out.print("-");

        }
        System.out.println();
    }

    /**
     * Test --max
     */
    @Test
    public void testSizeBudget() {
        announce("Test size budget");

        var fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory,
				     "--verbose", "--max", "1"});
        assertTrue("Size budget is 1 GB", fram.commandLine.getMaximumOutputSizeBytes() == 1_000_000_000);
	assertTrue("Has size budget", fram.commandLine.hasMaximumOutputSize()); 

	fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory,
				     "--verbose", "--max", "0.0001"});
        assertTrue("Size budget is 100 kB", fram.commandLine.getMaximumOutputSizeBytes() == 100_000);
	assertTrue("Has size budget", fram.commandLine.hasMaximumOutputSize()); 

	
        fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory, "--verbose"});
        assertTrue("No size budget", fram.commandLine.getMaximumOutputSizeBytes() == Long.MAX_VALUE);
	assertTrue("No maximum size", !fram.commandLine.hasMaximumOutputSize());        

    }
    

    
    /**
     * Test with cache enabled
     */
    @Test
    public void testCache() {
        announce("Test cache");
        Cache.deleteCache();
        subAnnounce("Run program with caching but no cache");
        run(new String[]{inputDirectory, outputDirectory, "--verbose", "--cache"},
                null);
        int[] counts = {9, 0, 0, 0, 1, 0, 0, 0, 0};
        checkRotations(counts);
        subAnnounce("Run program with caching but cache exists");
        run(new String[]{inputDirectory, outputDirectory, "--verbose", "--cache"},
                null);
        // Nothing will be rotated because the files all come from the cache
        int[] counts1 = {0, 0, 0, 0, 0, 0, 0, 0, 0};
        checkRotations(counts1);
        subAnnounce("Test cache clean");
        announce("test cache clean");
        Cache cache = new Cache();
        cache.createTestFile();
        cache.createTestEntry();
        cache.clean();
        cache.close();
    }

    /**
     * Test without cache enabled
     */
    @Test
    public void testNoCache() {
        announce("Test no cache");
        // Run program without caching
        run(new String[]{inputDirectory, outputDirectory, "--verbose"},
                null);
        int[] counts = {9, 0, 0, 0, 1, 0, 0, 0, 0};
        checkRotations(counts);
    }

    /**
     * Test checking if the output directory needs regenerating
     */
    @Test
    public void testCheckOption() {
        announce("Test check output directory needs regenerating");
        subAnnounce("Delete check file, if it exists");
        final var name = CheckProgramNeedsRunning.generateName(inputDirectory);
        final var checkFile = new File(System.getProperty("user.dir"), name);
        checkFile.delete();

        subAnnounce("Run program. Files will be regenerated since nothing to compare against");
        var fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory,
            "--verbose", "--check"});
        assertTrue("Renegerated files", fram.getProcessor().getChecker().getChangedFlag());

        subAnnounce("Run program again. Should not need regenerating");
        fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory,
            "--verbose", "--check"});
        assertFalse("Renegerated files", fram.getProcessor().getChecker().getChangedFlag());
    }

    /**
     * Test checking if the output directory needs regenerating
     */
    @Test
    public void testMinimumWidthOption() {
        announce("Test \"minimum width\" option");
        subAnnounce("Delete check file, if it exists");
        final String name = CheckProgramNeedsRunning.generateName(inputDirectory);
        final File checkFile = new File(System.getProperty("user.dir"), name);
        checkFile.delete();

        subAnnounce("Run program. Files will be regenerated since nothing to compare against");
        var fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory, "--verbose",
            "--check", "--minimumWidth=1024"});
        assertTrue("Renegerated files", fram.getProcessor().getChecker().getChangedFlag());
        for (var file : getOutputFiles()) {
            try {
                var imageWidth = getImageWidth(file);
                assertTrue(String.format(Locale.UK,
                        "%d >= 1024", imageWidth), imageWidth >= 1024);
                // Some of the original images are 5152 pixels wide
                assertTrue(String.format(Locale.UK,
                        "%d <= 5125", imageWidth), imageWidth <= 5152);
            } catch (IOException ex) {
                Logger.getLogger(FramTest.class.getName()).log(Level.SEVERE, null, ex);
            }
        }

        checkFile.delete();
        subAnnounce("Run program again. Should be regenerated");
        fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory, "--verbose",
            "--check", "--minimumWidth=4024"});
        for (var file : getOutputFiles()) {
            try {
                int imageWidth = getImageWidth(file);
                assertTrue(String.format(Locale.UK,
                        "%d >= 4024", imageWidth), imageWidth >= 4024);
                // Some of the original images are 5152 pixels wide
                assertTrue(String.format(Locale.UK,
                        "%d <= 5125", imageWidth), imageWidth <= 5152);
            } catch (IOException ex) {
                Logger.getLogger(FramTest.class.getName()).log(Level.SEVERE, null, ex);
            }
        }
        assertTrue("Renegerated files", fram.getProcessor().getChecker().getChangedFlag());
    }

    /**
     * Test option to write the filename on each output file. All it really does
     * is check that the option is accepted.
     */
    @Test
    public void testShowFilenameOption() {
        announce("Test show filename option");
        subAnnounce("Delete check file, if it exists");
        final var name = CheckProgramNeedsRunning.generateName(inputDirectory);
        final var checkFile = new File(System.getProperty("user.dir"), name);
        checkFile.delete();

        subAnnounce("Run program. Files should be regenerated since no check file present.");
        final var fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory,
            "--verbose", "--check", "--showFilename"});
        assertTrue("Renegerated files", fram.getProcessor().getChecker().getChangedFlag());
    }

    /**
     * Test option to write the file index number on each output file. All it
     * really does is check that the option is accepted.
     */
    @Test
    public void testIndexOption() {
        announce("Test show index number option");
        subAnnounce("Delete check file, if it exists");
        final var name = CheckProgramNeedsRunning.generateName(inputDirectory);
        final var checkFile = new File(System.getProperty("user.dir"), name);
        checkFile.delete();

        subAnnounce("Run program. Files should be regenerated since no check file present.");
        final var fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory, "--verbose", "--check", "--showIndex"});
        assertTrue("Renegerated files", fram.getProcessor().getChecker().getChangedFlag());
    }

    /**
     * Test that --showIndex and --cache causes --cache to be cancelled
     */
    @Test
    public void testShowIndexCache() {
        announce("Test show index suppresses the cache option");
        subAnnounce("Delete check file, if it exists");

        final var fram = new Fram();
        fram.runProgram(new String[]{inputDirectory, outputDirectory,
            "--verbose", "--cache", "--showIndex"});
        assertTrue("Cache suppressed", !fram.commandLine.isSet(CmdLineOptions.OptionEnum.CACHE)
                && fram.commandLine.isSet(CmdLineOptions.OptionEnum.SHOW_INDEX));
    }
    
    /**
     * Test operation of --extraExclusion
     */
    @Test
    public void testExtraExcludedFiles() {
        announce("Test extra included files");
        Set<String> expectedFiles = new HashSet<>();
        for (var index = 0; index < 6; index++) {
            expectedFiles.add(String.format("%06d.jpg", index));
        }
        run(new String[]{inputDirectory, outputDirectory,
            "--verbose", "--extraExclusion=exclude.txt"}, expectedFiles);
    }

    /**
     * Get a list of the output files from the program
     *
     * @return list of output files
     */
    private File[] getOutputFiles() {
        var outputDir = new File(outputDirectory);
        var createdDir = new File(outputDir, "000000");
        return createdDir.listFiles();
    }

    /**
     * Get with width of the specified image
     *
     * @param file image file
     * @return width in pixels
     * @throws IOException
     */
    private int getImageWidth(File file) throws IOException {
        var bufferedImage = ImageIO.read(file);
        return bufferedImage.getWidth();
    }

}
