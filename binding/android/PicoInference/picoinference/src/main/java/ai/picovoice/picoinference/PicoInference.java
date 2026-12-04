/*
    Copyright 2026 Picovoice Inc.
    You may not use this file except in compliance with the license. A copy of the license is
    located in the "LICENSE" file accompanying this source.
    Unless required by applicable law or agreed to in writing, software distributed under the
    License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
    express or implied. See the License for the specific language governing permissions and
    limitations under the License.
*/


package ai.picovoice.picoinference;

import android.content.Context;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

import ai.picovoice.picoinference.*;

/**
 * Android binding for picoInference.
 */
public class PicoInference {
    private static boolean isExtracted;
    private static String _sdk = "android";

    static {
        System.loadLibrary("pv_picoinference");
    }

    private long handle;
    private String[] programs = null;

    public static void setSdk(String sdk) {
        PicoInference._sdk = sdk;
    }

    /**
     * Lists all available devices that picoInference can use for inference.
     * Each entry in the list can be used as the `device` argument when initializing picoInference.
     *
     * @return Array of all available devices that picoInference can be used for inference.
     * @throws PicoInferenceException if getting available devices fails.
     */
    public static String[] getAvailableDevices() throws PicoInferenceException {
        return PicoInferenceNative.listHardwareDevices();
    }

    /**
     * Constructor.
     *
     * @param accessKey AccessKey obtained from Picovoice Console
     * @param modelPath Absolute path to the file containing picoInference models.
     * @param programs An array of strings representing the programs defined in the model file.
     * @param device String representation of the device (e.g., CPU or GPU) to use. If set to `best`, the most
     *      suitable device is selected automatically. If set to `gpu`, the engine uses the first available GPU device.
     *      To select a specific GPU device, set this argument to `gpu:${GPU_INDEX}`, where `${GPU_INDEX}` is the index
     *      of the target GPU. If set to `cpu`, the engine will run on the CPU with the default number of threads.
     *      To specify the number of threads, set this argument to `cpu:${NUM_THREADS}`, where `${NUM_THREADS}`
     *      is the desired number of threads.
     * @throws PicoInferenceException if there is an error while initializing picoInference.
     */
    private PicoInference(String accessKey,
                  String modelPath,
                  String[] programs,
                  String device) throws PicoInferenceException {
        PicoInferenceNative.setSdk(PicoInference._sdk);

        this.programs = programs;

        handle = PicoInferenceNative.init(
                accessKey,
                modelPath,
                device);
    }

    /**
     * Releases resources acquired by PicoInference.
     */
    public void delete() {
        if (handle != 0) {
            PicoInferenceNative.delete(handle);
            handle = 0;
        }
    }

    /**
     * Runs a given program on the output and input arguments.
     *
     * @param program Program name. Must match one of the programs provided during init.
     * @param outputs An array of mutable byte arrays that program outputs will be written to.
     * @param inputs An array of immutable bytes objects that program reads as inputs.
     * @throws PicoInferenceException if there is an error while running picoInference.
     */
    public void run(String program, byte[][] outputs, byte[][] inputs) throws PicoInferenceException {
        if (handle == 0) {
            throw new PicoInferenceInvalidStateException("Attempted to call PicoInference process after delete.");
        }

        int programIndex = -1;
        for (int i = 0; i < this.programs.length; i++) {
            if (this.programs[i].equals(program)) {
                program_index = i;
                break;
            }
        }
        if (programIndex == -1) {
            throw new PicoInferenceInvalidArgumentException("Not a valid program.");
        }

        try {
            for (int i = 0; i < outputs.length; i++) {
                PicoInferenceNative.allocate(handle, i, outputs[i].length);
            }
            for (int i = 0; i < inputs.length; i++) {
                PicoInferenceNative.allocate(handle, outputs.length + i, inputs[i].length);
            }

            for (int i = 0; i < inputs.length; i++) {
                PicoInferenceNative.copyTo(handle, outputs.length + i, inputs[i], 0, inputs[i].length);
            }

            PicoInferenceNative.execute(handle, programIndex);

            for (int i = 0; i < outputs.length; i++) {
                PicoInferenceNative.copyFrom(handle, i, outputs[i], 0, outputs[i].length);
            }
        } finally {
            for (int i = 0; i < outputs.length + inputs.length; i++) {
                PicoInferenceNative.free(handle, i);
            }
        }
    }

    /**
     * Getter for version.
     *
     * @return Version.
     */
    public String getVersion() {
        return PicoInferenceNative.getVersion();
    }

    private static String extractResource(Context context,
                                   InputStream srcFileStream,
                                   String dstFilename) throws IOException {
        InputStream is = new BufferedInputStream(srcFileStream, 256);
        OutputStream os = new BufferedOutputStream(context.openFileOutput(dstFilename, Context.MODE_PRIVATE), 256);
        int r;
        while ((r = is.read()) != -1) {
            os.write(r);
        }
        os.flush();

        is.close();
        os.close();
        return new File(context.getFilesDir(), dstFilename).getAbsolutePath();
    }

    /**
     * Builder for creating an instance of picoInference.
     */
    public static class Builder {
        private String accessKey = null;
        private String modelPath = null;
        private String[] programs = null;
        private String device = null;

        /**
         * Setter the AccessKey.
         *
         * @param accessKey AccessKey obtained from Picovoice Console
         */
        public Builder setAccessKey(String accessKey) {
            this.accessKey = accessKey;
            return this;
        }

        /**
         * Setter for the absolute path to the file containing picoInference model parameters.
         *
         * @param modelPath Absolute path to the file containing picoInference model parameters.
         */
        public Builder setModelPath(String modelPath) {
            this.modelPath = modelPath;
            return this;
        }

        /**
         * Setter for programs defined in the model file.
         *
         * @param programs An array of strings representing the programs defined in the model file.
         */
        public Builder setPrograms(String[] programs) {
            this.programs = programs;
            return this;
        }

        /**
         * Setter for device.
         *
         * @param device String representation of the device
         */
        public Builder setDevice(String device) {
            this.device = device;
            return this;
        }

        /**
         * Creates an instance of picoInference.
         */
        public PicoInference build(Context context) throws PicoInferenceException {
            if (accessKey == null || accessKey.equals("")) {
                throw new PicoInferenceInvalidArgumentException("No accessKey provided to PicoInference.");
            }

            if (modelPath == null || modelPath.equals("")) {
                throw new PicoInferenceInvalidArgumentException("No modelPath provided to PicoInference.");
            } else {
                File modelFile = new File(modelPath);
                String modelFilename = modelFile.getName();
                if (!modelFile.exists() && !modelFilename.equals("")) {
                    try {
                        modelPath = extractResource(context,
                                context.getAssets().open(modelPath),
                                modelFilename);
                    } catch (IOException ex) {
                        throw new PicoInferenceIOException(ex);
                    }
                }
            }

            if (device == null) {
                device = "best";
            }

            return new PicoInference(
                    accessKey,
                    modelPath,
                    programs,
                    device);
        }
    }
}
