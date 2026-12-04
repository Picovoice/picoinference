# picoInference

[![GitHub release](https://img.shields.io/github/release/Picovoice/picoinference.svg)](https://github.com/Picovoice/picoinference/releases)
[![GitHub](https://img.shields.io/github/license/Picovoice/picoinference)](https://github.com/Picovoice/picoinference/)

[![Maven Central](https://img.shields.io/maven-central/v/ai.picovoice/picoinference-android?label=maven-central%20%5Bandroid%5D)](https://repo1.maven.org/maven2/ai/picovoice/picoinference-android/)
[![PyPI](https://img.shields.io/pypi/v/pvpicoinference)](https://pypi.org/project/pvpicoinference/)

Made in Vancouver, Canada by [Picovoice](https://picovoice.ai)

[![Twitter URL](https://img.shields.io/twitter/url?label=%40AiPicovoice&style=social&url=https%3A%2F%2Ftwitter.com%2FAiPicovoice)](https://twitter.com/AiPicovoice)<!-- markdown-link-check-disable-line -->
[![YouTube Channel Views](https://img.shields.io/youtube/channel/views/UCAdi9sTCXLosG1XeqDwLx7w?label=YouTube&style=social)](https://www.youtube.com/channel/UCAdi9sTCXLosG1XeqDwLx7w)

picoInference is a cross-platform, on-device AI inference engine designed to run AI models on embedded, mobile, and desktop applications. picoInference is:

- Private; All processing runs locally.
- Compact and Computationally-Efficient
- Cross-Platform:
    - Linux (x86_64), macOS (x86_64, arm64), and Windows (x86_64, arm64)
    - Android and iOS
    - Raspberry Pi (4 and 5)

## Table of Contents

- [picoInference](#picoinference)
    - [Table of Contents](#table-of-contents)
    - [Overview](#overview)
    - [AccessKey](#accesskey)
    - [SDKs](#sdks)
        - [Python](#python)
        - [Android](#android)

## Overview

[picoInference](https://picovoice.ai/technologies/on-device-inference/) distills Picovoice's research in model training and inference into a production-grade local inference engine. Instead of relying on cloud round-trips or heavy general-purpose runtimes, it executes compiled programs directly on local device memory buffers across supported hardware targets.

## AccessKey

AccessKey is your authentication and authorization token for deploying Picovoice SDKs, including picoInference. Anyone who is using Picovoice needs to have a valid AccessKey. You must keep your AccessKey secret. You would need internet connectivity to validate your AccessKey with Picovoice license servers even though inference is running 100% offline.

AccessKey also verifies that your usage is within the limits of your account. You can see your usage limits and real-time usage on your [Picovoice Console Profile](https://console.picovoice.ai/profile). To get, renew or adjust your usage limits, please reach out to our [Enterprise Sales Team](https://picovoice.ai/contact) or your existing Picovoice contact.

## SDKs

### Python

Install the Python SDK:

```console
pip3 install picoinference
```

Create an instance of the engine and run inference:

```python
import picoinference

access_key = "${ACCESS_KEY}" # AccessKey obtained from Picovoice Console (https://console.picovoice.ai/)
model_path = "${MODEL_PATH}"
programs = ["${PROGRAM_NAME}"] # e.g. 'init', 'process', 'cleanup'

picoinference = picoinference.create(
    access_key=access_key,
    model_path=model_path,
    programs=programs)

outputs = [...]
inputs = [...]

picoinference.run("${PROGRAM_NAME}", outputs, inputs)

picoinference.delete()
```

Replace `${ACCESS_KEY}` with yours obtained from [Picovoice Console](https://console.picovoice.ai/), `${MODEL_PATH}` with the path to your model file, `${PROGRAM_NAME}` with a program defined in your model file, and `${OUTPUT_SIZE_BYTES}` / `${INPUT_BYTES}` with your program's output size and input data.

### Android

To include the package in your Android project, ensure you have included `mavenCentral()` in your top-level `build.gradle` file and then add the following to your app's `build.gradle`:

```groovy
dependencies {
    implementation 'ai.picovoice:picoinference-android:${LATEST_VERSION}'
}
```

Create an instance of the engine and run inference:

```java
import ai.picovoice.picoinference.*;

final String accessKey = "${ACCESS_KEY}"; // AccessKey obtained from Picovoice Console ([https://console.picovoice.ai/](https://console.picovoice.ai/))
final String modelPath = "${MODEL_PATH}";
final String[] programs = new String[]{"${PROGRAM_NAME}"};

import ai.picovoice.picoinference.*;

final String accessKey = "${ACCESS_KEY}";
final String modelPath = "${MODEL_PATH}";
final String[] programs = new String[]{"${PROGRAM_NAME}"};

try {
    PicoInference picoInference = new PicoInference.Builder()
            .setAccessKey(accessKey)
            .setModelPath(modelPath)
            .setPrograms(programs)
            .build(appContext);
} catch (PicoInferenceException ex) { }

byte[][] outputs = new byte[][]{ output, ... };
byte[][] inputs = new byte[][]{ input, ... };

picoInference.run("${PROGRAM_NAME}", outputs, inputs)

picoInference.delete()
```

Replace `${ACCESS_KEY}` with yours obtained from [Picovoice Console](https://console.picovoice.ai/), `${MODEL_PATH}` with the path to your model file or asset, `${PROGRAM_NAME}` with a program defined in your model file.
