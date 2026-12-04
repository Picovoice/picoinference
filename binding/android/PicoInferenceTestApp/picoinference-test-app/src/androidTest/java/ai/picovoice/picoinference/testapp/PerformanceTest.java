package ai.picovoice.picoinference.testapp;

import static org.junit.Assert.assertTrue;

import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import ai.picovoice.picoinference.PicoInference;

@RunWith(AndroidJUnit4.class)
public class PerformanceTest extends BaseTest {

    @Test
    public void testPerformance() throws Exception {
        String iterationString = appContext.getString(R.string.numTestIterations);
        String thresholdString = appContext.getString(R.string.performanceThresholdSec);
        Assume.assumeNotNull(thresholdString);
        Assume.assumeFalse(thresholdString.isEmpty());

        int numTestIterations = 100;
        try {
            numTestIterations = Integer.parseInt(iterationString);
        } catch (NumberFormatException ignored) {
        }
        double performanceThresholdSec = Double.parseDouble(thresholdString);

        File modelPath = new File(getModelFilepath("test_addi64.pv"));
        String[] programs = new String[]{"init", "cleanup", "process"};

        PicoInference p = new PicoInference.Builder()
                .setAccessKey(accessKey)
                .setModelPath(modelPath.getAbsolutePath())
                .setDevice(device)
                .setPrograms(programs)
                .build(appContext);

        p.run("init", new byte[][]{}, new byte[][]{});

        byte[] outputBytes = new byte[8];
        byte[] inputBytes = ByteBuffer.allocate(8)
                .order(ByteOrder.nativeOrder())
                .putLong(87L)
                .array();

        long totalNSec = 0;
        for (int i = 0; i < numTestIterations; i++) {
            long before = System.nanoTime();
            p.run("process", new byte[][]{outputBytes}, new byte[][]{inputBytes});
            long after = System.nanoTime();
            totalNSec += (after - before);
        }
        p.run("cleanup", new byte[][]{}, new byte[][]{});
        p.delete();

        double avgNSec = totalNSec / (double) numTestIterations;
        double avgSec = ((double) Math.round(avgNSec * 1e-6)) / 1000.0;
        assertTrue(
                String.format("Expected threshold (%.3fs), run took (%.3fs)", performanceThresholdSec, avgSec),
                avgSec <= performanceThresholdSec
        );
    }
}
