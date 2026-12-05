# picoInference Binding for Android

Made in Vancouver, Canada by [Picovoice](https://picovoice.ai)

## Compatibility

- Android 5.0+ (API 21+)

## Installation

picoInference can be found on Maven Central. To include the package in your Android project, ensure you have included `mavenCentral()` in your top-level `build.gradle` file and then add the following to your app's `build.gradle`:

```groovy
dependencies {
    // ...
    implementation 'ai.picovoice:picoinference-android:${LATEST_VERSION}'
}
```

## AccessKey

picoInference requires a valid Picovoice `AccessKey` at initialization. `AccessKey` acts as your credentials when using picoInference SDKs.
You can get your `AccessKey` for free. Make sure to keep your `AccessKey` secret.
Signup or Login to [Picovoice Console](https://console.picovoice.ai/) to get your `AccessKey`.

## Permissions

To enable internet access with your Android device's microphone you must add the following line to your `AndroidManifest.xml` file:
```xml
<uses-permission android:name="android.permission.INTERNET" />
```

## Usage

Create an instance of the engine with the picoInference Builder class by passing in the accessKey and Android app context:

```java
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
```

Run one or more of the defined programs in the model:

```java
byte[] output = new byte[]{};
byte[] input = new byte[]{};

byte[][] outputs = new byte[][]{ output, ... };
byte[][] inputs = new byte[][]{ input, ... };

picoInference.run("${PROGRAM_NAME}", outputs, inputs)
```

When done resources have to be released explicitly:

```java
picoInference.delete()
```

