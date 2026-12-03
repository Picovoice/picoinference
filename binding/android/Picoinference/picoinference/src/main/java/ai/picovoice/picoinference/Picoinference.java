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

import ai.picovoice.picoinference.exception.PicoinferenceException;

/**
 */
public class Picoinference {
    private static boolean isExtracted;
    private static String _sdk = "android";

    static {
        System.loadLibrary("pv_picoinference");
    }

    private long handle;

    public static void setSdk(String sdk) {
        Picoinference._sdk = sdk;
    }

    /**
     */
    public static String[] getAvailableDevices() throws PicoinferenceException {
        return PicoinferenceNative.listHardwareDevices();
    }

    /**
     */
    private Picoinference(String accessKey,
                  String modelPath,
                  String device,
                  String contextPath,
                  float sensitivity,
                  float endpointDurationSec,
                  boolean requireEndpoint) throws PicoinferenceException {
        PicoinferenceNative.setSdk(Picoinference._sdk);

        handle = PicoinferenceNative.init(
                accessKey,
                modelPath,
                device,
                contextPath,
                sensitivity,
                endpointDurationSec,
                requireEndpoint);
    }

    /**
     * Releases resources acquired by Picoinference.
     */
    public void delete() {
        if (handle != 0) {
            PicoinferenceNative.delete(handle);
            handle = 0;
        }
    }

    /**
     */
    public boolean run(short[] pcm) throws PicoinferenceException {
        if (handle == 0) {
            throw new PicoinferenceInvalidStateException("Attempted to call Picoinference process after delete.");
        }
        if (pcm == null) {
            throw new PicoinferenceInvalidArgumentException("Passed null frame to Picoinference process.");
        }

        if (pcm.length != getFrameLength()) {
            throw new PicoinferenceInvalidArgumentException(
                    String.format("Picoinference process requires frames of length %d. " +
                            "Received frame of size %d.", getFrameLength(), pcm.length));
        }

        isFinalized = PicoinferenceNative.process(handle, pcm);
        return isFinalized;
    }

    /**
     * Getter for version.
     *
     * @return Version.
     */
    public String getVersion() {
        return PicoinferenceNative.getVersion();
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
        private String device = null;

        public Builder setAccessKey(String accessKey) {
            this.accessKey = accessKey;
            return this;
        }

        public Builder setModelPath(String modelPath) {
            this.modelPath = modelPath;
            return this;
        }

        public Builder setDevice(String device) {
            this.device = device;
            return this;
        }

        /**
         */
        public Picoinference build(Context context) throws PicoinferenceException {
            if (accessKey == null || accessKey.equals("")) {
                throw new PicoinferenceInvalidArgumentException("No accessKey provided to Picoinference.");
            }

            if (modelPath == null || modelPath.equals("")) {
                throw new PicoinferenceInvalidArgumentException("No modelPath provided to Picoinference.");
            } else {
                File modelFile = new File(modelPath);
                String modelFilename = modelFile.getName();
                if (!modelFile.exists() && !modelFilename.equals("")) {
                    try {
                        modelPath = extractResource(context,
                                context.getAssets().open(modelPath),
                                modelFilename);
                    } catch (IOException ex) {
                        throw new PicoinferenceIOException(ex);
                    }
                }
            }

            if (device == null) {
                device = "best";
            }

            return new Picoinference(
                    accessKey,
                    modelPath,
                    device);
        }
    }
}
