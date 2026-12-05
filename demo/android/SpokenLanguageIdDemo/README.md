# Spoken Language Identification Demo

## Setup

Replace `"${YOUR_ACCESS_KEY_HERE}"` inside [MainActivity.java](spokenlanguageid-demo-app/src/main/java/ai/picovoice/spokenlanguageiddemo/MainActivity.java)
with your AccessKey obtained from [Picovoice Console](https://console.picovoice.ai/).

Copy your model file into the [spokenlanguageid-demo-app/src/main/assets](spokenlanguageid-demo-app/src/main/assets) directory.
Ensure the value of model name variable `modelName` in [Hyperparameters.java](spokenlanguageid-demo-app/src/main/java/ai/picovoice/spokenlanguageiddemo/Hyperparameters.java) matches the filename of the copied model.

## AccessKey

picoInference requires a valid Picovoice `AccessKey` at initialization. `AccessKey` acts as your credentials when using picoInference SDKs.
You can get your `AccessKey` for free. Make sure to keep your `AccessKey` secret.
Signup or Login to [Picovoice Console](https://console.picovoice.ai/) to get your `AccessKey`.

## Usage

Launch the demo on your phone using Android Studio.

1. Press the record button.
2. Start talking. The language with the highest confidence score will appear in the layout above.
