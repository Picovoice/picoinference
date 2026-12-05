# picoInference Spoken-Language-Id Demos

Made in Vancouver, Canada by [Picovoice](https://picovoice.ai)


## Compatibility

- Python 3.10+
- Runs on Linux (x86_64), macOS (x86_64, arm64), Windows (x86_64, arm64), and Raspberry Pi (4, 5).


## AccessKey

picoInference requires a valid Picovoice `AccessKey` at initialization. `AccessKey` acts as your credentials when using picoInference SDKs.
Signup or Login to [Picovoice Console](https://console.picovoice.ai/) to get your `AccessKey`. Make sure to keep your `AccessKey` secret.

## Usage

### Microphone Demo

You need a working microphone connected to your machine for this demo. Run the following in the terminal:

```console
python3 demo_mic.py \
    --access-key ${ACCESS_KEY} \
    --picoinference-model-path ${PICOINFERENCE_MODEL_PATH} \
    --picoinference-config-path ${PICOINFERENCE_CONFIG_PATH}
```

Replace `${ACCESS_KEY}` with yours obtained from Picovoice Console.
Replace `${PICOINFERENCE_MODEL_PATH}` with yours obtained from [huggingface](https://huggingface.co/Picovoice/speechbrain-lang-id-voxlingua107-ecapa-400).
Replace `${PICOINFERENCE_CONFIG_PATH}` with the path to the config for your current model. The config for `speechbrain-lang-id-voxlingua107-ecapa-400` is `voxlingua107.json` found in this directory.

### File Demo

Run the following in the terminal:

```console
python3 demo_file.py \
    --access-key ${ACCESS_KEY} \
    --picoinference-model-path ${PICOINFERENCE_MODEL_PATH} \
    --audio-path ${AUDIO_PATH}
```
Replace `${ACCESS_KEY}` with yours obtained from Picovoice Console.
Replace `${PICOINFERENCE_MODEL_PATH}` with yours obtained from [huggingface](https://huggingface.co/Picovoice/speechbrain-lang-id-voxlingua107-ecapa-400).
Replace `${AUDIO_PATH}` with a path to a compatible (single-channel, 16 kHz, 16-bit PCM) wav file you wish to identify.
