/*
    Copyright 2026 Picovoice Inc.

    You may not use this file except in compliance with the license. A copy of the license is
    located in the "LICENSE" file accompanying this source.

    Unless required by applicable law or agreed to in writing, software distributed under the
    License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
    express or implied. See the License for the specific language governing permissions and
    limitations under the License.
*/

package ai.picovoice.spokenlanguageiddemo;

public class SpeechBrainFbank {

    private final int sampleRate;
    private final int nFft;
    private final int winLength;
    private final int hopLength;
    private final int nMels;
    private final int nFreqBins;
    private final double fMin;
    private final double fMax;
    private final double topDb;

    private final double[] hammingWindow;
    private final double[][] melFilterbank; // [nMels][nFreqBins]
    private final double[][] cosTable;      // [nFreqBins][nFft]
    private final double[][] sinTable;      // [nFreqBins][nFft]

    /**
     * Default constructor with values for speechbrain/lang-id-voxlingua107-ecapa
     */
    public SpeechBrainFbank() {
        this(16000, 400, 25 * 16, 10 * 16, 60, 0.0, 8000.0, 80.0);
    }

    public SpeechBrainFbank(
            int sampleRate,
            int nFft,
            int winLength,
            int hopLength,
            int nMels,
            double fMin,
            double fMax,
            double topDb
    ) {
        this.sampleRate = sampleRate;
        this.nFft = nFft;
        this.winLength = winLength;
        this.hopLength = hopLength;
        this.nMels = nMels;
        this.nFreqBins = nFft / 2 + 1;
        this.fMin = fMin;
        this.fMax = fMax;
        this.topDb = topDb;

        this.hammingWindow = createPeriodicHammingWindow(winLength);
        this.melFilterbank = createMelFilterbank();
        this.cosTable = new double[nFreqBins][nFft];
        this.sinTable = new double[nFreqBins][nFft];
        precomputeDftTables();
    }

    public float[][] extractFeatures(float[] waveform, boolean stdNorm) {
        double[][] fbanks = computeFbank(waveform);
        return meanVarNorm(fbanks, stdNorm);
    }

    public double[][] computeFbank(float[] waveform) {
        int pad = nFft / 2;
        double[] padded = new double[waveform.length + 2 * pad];
        for (int i = 0; i < waveform.length; i++) {
            padded[i + pad] = waveform[i];
        }

        int numFrames = 1 + (padded.length - nFft) / hopLength;
        if (numFrames <= 0) {
            return new double[0][nMels];
        }

        double[][] fbanks = new double[numFrames][nMels];
        double[] frame = new double[nFft];
        double[] powerSpec = new double[nFreqBins];
        double globalMaxDb = Double.NEGATIVE_INFINITY;

        for (int t = 0; t < numFrames; t++) {
            int offset = t * hopLength;

            for (int n = 0; n < winLength; n++) {
                frame[n] = padded[offset + n] * hammingWindow[n];
            }
            for (int n = winLength; n < nFft; n++) {
                frame[n] = 0.0;
            }

            for (int k = 0; k < nFreqBins; k++) {
                double re = 0.0;
                double im = 0.0;
                double[] cosK = cosTable[k];
                double[] sinK = sinTable[k];
                for (int n = 0; n < nFft; n++) {
                    double sample = frame[n];
                    re += sample * cosK[n];
                    im -= sample * sinK[n];
                }
                powerSpec[k] = re * re + im * im;
            }

            for (int m = 0; m < nMels; m++) {
                double energy = 0.0;
                double[] filter = melFilterbank[m];
                for (int k = 0; k < nFreqBins; k++) {
                    energy += powerSpec[k] * filter[k];
                }
                double db = 10.0 * Math.log10(Math.max(energy, 1e-10));
                fbanks[t][m] = db;
                if (db > globalMaxDb) {
                    globalMaxDb = db;
                }
            }
        }

        double minDb = globalMaxDb - topDb;
        for (int t = 0; t < numFrames; t++) {
            for (int m = 0; m < nMels; m++) {
                if (fbanks[t][m] < minDb) {
                    fbanks[t][m] = minDb;
                }
            }
        }

        return fbanks;
    }

    private float[][] meanVarNorm(double[][] fbanks, boolean stdNorm) {
        int numFrames = fbanks.length;
        float[][] norm = new float[numFrames][nMels];
        if (numFrames == 0) {
            return norm;
        }

        for (int m = 0; m < nMels; m++) {
            double sum = 0.0;
            for (int t = 0; t < numFrames; t++) {
                sum += fbanks[t][m];
            }
            double mean = sum / numFrames;

            double invStd = 1.0;
            if (stdNorm) {
                double varSum = 0.0;
                for (int t = 0; t < numFrames; t++) {
                    double diff = fbanks[t][m] - mean;
                    varSum += diff * diff;
                }
                double std = Math.sqrt((varSum / numFrames) + 1e-10);
                invStd = 1.0 / std;
            }

            for (int t = 0; t < numFrames; t++) {
                norm[t][m] = (float) ((fbanks[t][m] - mean) * invStd);
            }
        }

        return norm;
    }

    private double[] createPeriodicHammingWindow(int length) {
        double[] window = new double[length];
        for (int n = 0; n < length; n++) {
            window[n] = 0.54 - 0.46 * Math.cos(2.0 * Math.PI * n / length);
        }
        return window;
    }

    private void precomputeDftTables() {
        for (int k = 0; k < nFreqBins; k++) {
            double angleStep = 2.0 * Math.PI * k / nFft;
            for (int n = 0; n < nFft; n++) {
                double angle = angleStep * n;
                cosTable[k][n] = Math.cos(angle);
                sinTable[k][n] = Math.sin(angle);
            }
        }
    }

    private double[][] createMelFilterbank() {
        double[][] filters = new double[nMels][nFreqBins];

        double melMin = hzToMel(fMin);
        double melMax = hzToMel(fMax);

        double[] hzPoints = new double[nMels + 2];
        for (int i = 0; i < nMels + 2; i++) {
            double mel = melMin + (melMax - melMin) * i / (nMels + 1);
            hzPoints[i] = melToHz(mel);
        }

        double[] fftFreqs = new double[nFreqBins];
        for (int k = 0; k < nFreqBins; k++) {
            fftFreqs[k] = (double) k * sampleRate / nFft;
        }

        for (int m = 0; m < nMels; m++) {
            double fLeft = hzPoints[m];
            double fCenter = hzPoints[m + 1];
            double fRight = hzPoints[m + 2];

            for (int k = 0; k < nFreqBins; k++) {
                double freq = fftFreqs[k];
                if (freq > fLeft && freq <= fCenter) {
                    filters[m][k] = (freq - fLeft) / (fCenter - fLeft);
                } else if (freq > fCenter && freq < fRight) {
                    filters[m][k] = (fRight - freq) / (fRight - fCenter);
                }
            }
        }

        return filters;
    }

    private static double hzToMel(double hz) {
        return 2595.0 * Math.log10(1.0 + hz / 700.0);
    }

    private static double melToHz(double mel) {
        return 700.0 * (Math.pow(10.0, mel / 2595.0) - 1.0);
    }
}