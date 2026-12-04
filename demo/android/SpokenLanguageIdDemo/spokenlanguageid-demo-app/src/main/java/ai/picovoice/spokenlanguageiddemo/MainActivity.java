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

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.ToggleButton;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ai.picovoice.android.voiceprocessor.VoiceProcessor;
import ai.picovoice.android.voiceprocessor.VoiceProcessorException;
import ai.picovoice.picoinference.PicoInference;
import ai.picovoice.picoinference.PicoInferenceActivationException;
import ai.picovoice.picoinference.PicoInferenceActivationLimitException;
import ai.picovoice.picoinference.PicoInferenceActivationRefusedException;
import ai.picovoice.picoinference.PicoInferenceActivationThrottledException;
import ai.picovoice.picoinference.PicoInferenceException;
import ai.picovoice.picoinference.PicoInferenceInvalidArgumentException;

public class MainActivity extends AppCompatActivity {
    private static final String ACCESS_KEY = "${YOUR_ACCESS_KEY_HERE}";

    private static final float minimumConfidence = 0.2f;
    private static final float inferenceWindowSec = 4;
    private static final float inferenceShiftSec = 1;

    private final ExecutorService inferenceExecutor = Executors.newSingleThreadExecutor();

    private final int voiceProcessorSampleRate = 16000;
    private final int inferenceFrameLength = (int) (inferenceWindowSec * voiceProcessorSampleRate);
    private final int inferenceFrameShift = (int) (inferenceShiftSec * voiceProcessorSampleRate);

    private final int voiceProcessorFrameLength = inferenceFrameShift;

    private final ArrayList<Short> pcmBuffer = new ArrayList<>();
    private final VoiceProcessor voiceProcessor = VoiceProcessor.getInstance();

    public PicoInference handle;
    public SpeechBrainFbank extractor;

    LinearLayout scoresLayout;

    private float[] process(short[] pcmFrame) throws PicoInferenceException {
        float[] pcmFrameFloat = new float[pcmFrame.length];
        for (int i = 0 ; i < pcmFrame.length; i++) {
            pcmFrameFloat[i] = (float) (pcmFrame[i] / 32768.0);
        }

        long startTime = System.nanoTime();

        float[][] feats = extractor.extractFeatures(pcmFrameFloat, false);

        byte[] outputBytes = new byte[Hyperparameters.numClasses * 4];
        byte[] inputFeaturesBytes = new byte[feats.length * feats[0].length * 4];
        byte[] inputLengthsBytes = new byte[8];

        FloatBuffer inputFeaturesBuffer = ByteBuffer.wrap(inputFeaturesBytes)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        for (float[] feat: feats) {
            inputFeaturesBuffer.put(feat);
        }

        ByteBuffer.wrap(inputLengthsBytes).order(ByteOrder.nativeOrder()).putLong((long) feats.length);


        handle.run("process", new byte[][]{outputBytes}, new byte[][]{inputFeaturesBytes, inputLengthsBytes});

        FloatBuffer outputBuffer = ByteBuffer.wrap(outputBytes)
                .order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        float[] probabilities = new float[Hyperparameters.numClasses];
        for (int i = 0; i < probabilities.length; i++) {
            probabilities[i] = (float) Math.exp(outputBuffer.get(i));
        }

        long endTime = System.nanoTime();

        double duration_ms = (endTime - startTime) / 1000000;
        double rtf = duration_ms / (((double) pcmFrame.length / voiceProcessorSampleRate) * 1000);
        Log.i("PICOVOICE", "RTF " + rtf);

        runOnUiThread(() -> {
            TextView recordingTextView = findViewById(R.id.recordingTextView);
            recordingTextView.setText(String.format("RTF: %.02f",rtf));
        });

        return probabilities;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.picoinference_demo);

        scoresLayout = findViewById(R.id.scoresLayout);

        try {
            PicoInference.Builder builder = new PicoInference.Builder()
                    .setAccessKey(ACCESS_KEY)
                    .setModelPath(Hyperparameters.modelName)
                    .setPrograms(new String[] {"init", "cleanup", "process"})
                    .setDevice("cpu:1");
            handle = builder.build(getApplicationContext());
        } catch (PicoInferenceInvalidArgumentException e) {
            displayError(e.getMessage());
        } catch (PicoInferenceActivationException e) {
            displayError("AccessKey activation error");
        } catch (PicoInferenceActivationLimitException e) {
            displayError("AccessKey reached its device limit");
        } catch (PicoInferenceActivationRefusedException e) {
            displayError("AccessKey refused");
        } catch (PicoInferenceActivationThrottledException e) {
            displayError("AccessKey has been throttled");
        } catch (PicoInferenceException e) {
            displayError("Failed to initialize picoInference " + e.getMessage());
        }

        extractor = new SpeechBrainFbank();

        try {
            handle.run("init", new byte[][]{}, new byte[][]{});
        } catch (PicoInferenceException e) {
            displayError("Failed to cleanup picoInference");
        }

        voiceProcessor.addFrameListener(frame -> {
            for(short pcm: frame) {
                pcmBuffer.add(pcm);
            }

            if (pcmBuffer.size() >= inferenceFrameShift) {
                final int frameSize = Math.min(pcmBuffer.size(), inferenceFrameLength);

                short[] pcmFrame = new short[frameSize];
                for (int i = 0; i < frameSize; i++) {
                    pcmFrame[i] = pcmBuffer.get(i);
                }
                if (pcmBuffer.size() >= inferenceFrameLength) {
                    pcmBuffer.subList(0, inferenceFrameShift).clear();
                }

                inferenceExecutor.execute(() -> {
                    try {
                        float[] probabilities = process(pcmFrame);
                        updateProbabilitiesView(probabilities);
                    } catch (PicoInferenceException e) {
                        runOnUiThread(() -> displayError(e.toString()));
                    }
                });
            }
        });

        voiceProcessor.addErrorListener(error -> {
            runOnUiThread(() -> displayError(error.toString()));
        });
    }

    @Override
    protected void onDestroy() {
        try {
            handle.run("cleanup", new byte[][]{}, new byte[][]{});
        } catch (PicoInferenceException e) {
            displayError("Failed to cleanup picoInference");
        }

        super.onDestroy();
        handle.delete();
    }

    private void displayError(String message) {
        Log.e("PICOVOICE", message);
        TextView errorText = findViewById(R.id.errorTextView);
        errorText.setText(message);
        errorText.setVisibility(View.VISIBLE);

        ToggleButton recordButton = findViewById(R.id.recordButton);
        recordButton.setEnabled(false);
    }

    private void requestRecordPermission() {
        ActivityCompat.requestPermissions(
                this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                0);
    }

    @SuppressLint("SetTextI18n")
    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (grantResults.length == 0 || grantResults[0] == PackageManager.PERMISSION_DENIED) {
            ToggleButton toggleButton = findViewById(R.id.recordButton);
            toggleButton.toggle();
        } else {
            TextView recordingTextView = findViewById(R.id.recordingTextView);
            recordingTextView.setText("Recording...");
            try {
                voiceProcessor.start(voiceProcessorFrameLength, voiceProcessorSampleRate);
            } catch (VoiceProcessorException e) {
                displayError(e.toString());
            }
        }
    }

    @SuppressLint({"SetTextI18n", "DefaultLocale"})
    public void onRecordClick(View view) {
        ToggleButton recordButton = findViewById(R.id.recordButton);
        TextView recordingTextView = findViewById(R.id.recordingTextView);
        if (handle == null) {
            displayError("PicoInference is not initialized");
            recordButton.setChecked(false);
            return;
        }

        try {
            if (recordButton.isChecked()) {
                if (voiceProcessor.hasRecordAudioPermission(this)) {
                    recordingTextView.setText("Recording...");

                    voiceProcessor.start(voiceProcessorFrameLength, voiceProcessorSampleRate);
                } else {
                    requestRecordPermission();
                }
            } else {
                recordingTextView.setText("");
                voiceProcessor.stop();
                pcmBuffer.clear();
            }
        } catch (VoiceProcessorException e) {
            displayError(e.toString());
        }
    }

    private void updateProbabilitiesView(float[] probabilities) {
        runOnUiThread(() -> {
            scoresLayout.removeAllViews();

            int maxProbIndex = -1;
            float maxProbValue = 0;
            for (int i = 0; i < probabilities.length; i++) {
                if (probabilities[i] > maxProbValue) {
                    maxProbValue = probabilities[i];
                    maxProbIndex = i;
                }
            }

            if (maxProbIndex != -1 && maxProbValue >= minimumConfidence) {
                TextView textView = new TextView(this);
                textView.setText(Hyperparameters.labelsLong[maxProbIndex]);

                Float score = probabilities[maxProbIndex];

                ProgressBar scoresBar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
                scoresBar.setProgress((int) (score * 100));

                scoresLayout.addView(textView);
                scoresLayout.addView(scoresBar);
            } else {
                TextView textView = new TextView(this);
                textView.setText("(Language confidence below threshold)");
                scoresLayout.addView(textView);
            }

            scoresLayout.invalidate();
        });
    }
}
