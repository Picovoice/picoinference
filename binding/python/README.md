# picoInference Engine

Made in Vancouver, Canada by [Picovoice](https://picovoice.ai)

## Compatibility

- Python 3.10+
- Runs on Linux (x86_64), macOS (x86_64, arm64), Windows (x86_64, arm64), and Raspberry Pi (4, 5).

## Installation

```console
pip3 install picoinference
```

## AccessKey

picoInference requires a valid Picovoice `AccessKey` at initialization. `AccessKey` acts as your credentials when using picoInference SDKs.
You can get your `AccessKey` for free. Make sure to keep your `AccessKey` secret.
Signup or Login to [Picovoice Console](https://console.picovoice.ai/) to get your `AccessKey`.

## Usage

Create an instance of the engine:

```python
import picoinference

access_key = "${ACCESS_KEY}" # AccessKey obtained from Picovoice Console (https://console.picovoice.ai/)
model_path = "${MODEL_PATH}"
programs = ["${PROGRAM_NAME}"] # e.g. 'init', 'process', 'cleanup'

picoinference = picoinference.create(
    access_key=access_key,
    model_path=model_path,
    programs=programs)
```

Where `model_path` is the absolute path to model created using [Picovoice Console](https://console.picovoice.ai/).

Run one or more of the defined programs in the model:

```python
outputs = [...]
inputs = [...]

picoinference.run("${PROGRAM_NAME}", outputs, inputs)
```

When done resources have to be released explicitly:

```python
picoinference.delete()
```

## Demos
