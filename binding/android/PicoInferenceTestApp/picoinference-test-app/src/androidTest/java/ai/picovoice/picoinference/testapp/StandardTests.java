/*
    Copyright 2026 Picovoice Inc.

    You may not use this file except in compliance with the license. A copy of the license is
    located in the "LICENSE" file accompanying this source.

    Unless required by applicable law or agreed to in writing, software distributed under the
    License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
    express or implied. See the License for the specific language governing permissions and
    limitations under the License.
*/

package ai.picovoice.picoinference.testapp;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import ai.picovoice.picoinference.PicoInference;
import ai.picovoice.picoinference.PicoInferenceException;

import androidx.test.ext.junit.runners.AndroidJUnit4;

@RunWith(AndroidJUnit4.class)
public class StandardTests extends BaseTest {

    @Test
    public void testInitSuccess() throws PicoInferenceException, IOException {
        File modelPath = new File(getModelFilepath("test_addi64.pv"));
        String[] programs = new String[]{"init", "cleanup", "process"};

        PicoInference p = new PicoInference.Builder()
                .setAccessKey(accessKey)
                .setModelPath(modelPath.getAbsolutePath())
                .setDevice(device)
                .setPrograms(programs)
                .build(appContext);

        assertTrue(p.getVersion() != null && !p.getVersion().isEmpty());
        p.delete();
    }

    @Test
    public void testInitFailWithNoAccessKey() throws IOException {
        boolean didFail = false;
        File modelPath = new File(getModelFilepath("test_addi64.pv"));
        String[] programs = new String[]{"init", "cleanup", "process"};

        try {
            new PicoInference.Builder()
                    .setModelPath(modelPath.getAbsolutePath())
                    .setDevice(device)
                    .setPrograms(programs)
                    .build(appContext);
        } catch (PicoInferenceException e) {
            didFail = true;
        }

        assertTrue(didFail);
    }

    @Test
    public void testInitFailWithInvalidModelPath() {
        boolean didFail = false;
        File modelPath = new File(testResourcesPath, "bad_path/bad_path.pv");
        String[] programs = new String[]{"init", "cleanup", "process"};

        try {
            new PicoInference.Builder()
                    .setAccessKey(accessKey)
                    .setModelPath(modelPath.getAbsolutePath())
                    .setDevice(device)
                    .setPrograms(programs)
                    .build(appContext);
        } catch (PicoInferenceException e) {
            didFail = true;
        }

        assertTrue(didFail);
    }

    @Test
    public void testProcessSuccess() throws PicoInferenceException, IOException {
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

        p.run("process", new byte[][]{outputBytes}, new byte[][]{inputBytes});
        p.run("cleanup", new byte[][]{}, new byte[][]{});

        long result = ByteBuffer.wrap(outputBytes)
                        .order(ByteOrder.nativeOrder())
                        .getLong();
        p.delete();

        assertEquals(210L, result);
    }

    @Test
    public void testErrorStack() throws IOException {
        File modelPath = new File(getModelFilepath("test_addi64.pv"));
        String[] programs = new String[]{"init", "cleanup", "process"};

        String[] error = {};
        try {
             new PicoInference.Builder()
                    .setAccessKey("invalid")
                    .setModelPath(modelPath.getAbsolutePath())
                    .setDevice(device)
                    .setPrograms(programs)
                    .build(appContext);
        } catch (PicoInferenceException e) {
            error = e.getMessageStack();
        }

        assertTrue(0 < error.length);
        assertTrue(error.length <= 8);

        try {
            new PicoInference.Builder()
                    .setAccessKey("invalid")
                    .setModelPath(modelPath.getAbsolutePath())
                    .setDevice(device)
                    .setPrograms(programs)
                    .build(appContext);
        } catch (PicoInferenceException e) {
            for (int i = 0; i < error.length; i++) {
                assertEquals(e.getMessageStack()[i], error[i]);
            }
        }
    }
}
