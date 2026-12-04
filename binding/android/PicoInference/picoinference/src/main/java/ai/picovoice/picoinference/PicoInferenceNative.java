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

import ai.picovoice.picoinference.PicoInferenceException;

class PicoInferenceNative {
    static native long init(
            String accessKey,
            String modelPath,
            String device) throws PicoInferenceException;

    static native void delete(long object);

    static native void execute(
            long object,
            int programIndex) throws PicoInferenceException;

    static native void allocate(
            long object,
            int bufferIndex,
            int sizeBytes) throws PicoInferenceException;

    static native void free(
            long object,
            int bufferIndex) throws PicoInferenceException;

    static native void copyTo(
            long object,
            int dstIndex,
            byte[] src,
            int offsetBytes,
            int sizeBytes) throws PicoInferenceException;

    static native void copyFrom(
            long object,
            int srcIndex,
            byte[] dst,
            int offsetBytes,
            int sizeBytes) throws PicoInferenceException;

    static native String getVersion();

    static native void setSdk(String sdk);

    static native String[] listHardwareDevices() throws PicoInferenceException;
}
