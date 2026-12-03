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
import android.content.res.Resources;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ai.picovoice.picoinference.exception.*;

/**
 */
public class PicoInference {
    private static boolean isExtracted;
    private static String _sdk = "android";

    static {
        System.loadLibrary("pv_picoinference");
    }

    private long handle;
    private String[] _iface = null;

    public static void setSdk(String sdk) {
        PicoInference._sdk = sdk;
    }

    /**
     */
    public static String[] getAvailableDevices() throws PicoInferenceException {
        return PicoInferenceNative.listHardwareDevices();
    }

    /**
     */
    private PicoInference(String accessKey,
                  String modelPath,
                  String[] iface,
                  String device) throws PicoInferenceException {
        PicoInferenceNative.setSdk(PicoInference._sdk);

        _iface = iface;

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
     */
    public void run(String program, byte[][] outputs, byte[][] inputs) throws PicoInferenceException {
        if (handle == 0) {
            throw new PicoInferenceInvalidStateException("Attempted to call PicoInference process after delete.");
        }

        int program_index = -1;
        for (int i = 0; i < _iface.length; i++) {
            if (_iface[i].equals(program)) {
                program_index = i;
                break;
            }
        }
        if (program_index == -1) {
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

            PicoInferenceNative.execute(handle, program_index);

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
     */
    public static class Builder {
        private String accessKey = null;
        private String modelPath = null;
        private String[] iface = null;
        private String device = null;

        public Builder setAccessKey(String accessKey) {
            this.accessKey = accessKey;
            return this;
        }

        public Builder setModelPath(String modelPath) {
            this.modelPath = modelPath;
            return this;
        }

        public Builder setIface(String[] iface) {
            this.iface = iface;
            return this;
        }

        public Builder setDevice(String device) {
            this.device = device;
            return this;
        }

        /**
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
                    iface,
                    device);
        }
    }
}
