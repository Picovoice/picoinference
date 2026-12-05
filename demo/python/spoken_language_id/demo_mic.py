import argparse
import json
import os
import time

import picoinference
import sounddevice as sd
import torch
from speechbrain.lobes.features import Fbank
from speechbrain.processing.features import InputNormalization


def audio_stream(sample_rate: int):
    with sd.InputStream(samplerate=sample_rate, channels=1, dtype='float32') as stream:
        while True:
            audio_np, overflowed = stream.read(sample_rate)
            if overflowed:
                raise RuntimeError("Warning: Audio buffer overflowed")
            yield torch.from_numpy(audio_np.copy()).T


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--access-key", type=str, required=True)
    parser.add_argument("--picoinference-model-path", type=str, required=True)
    parser.add_argument("--picoinference-config-path", type=str, required=True)
    parser.add_argument("--num-threads", type=int, default=1)
    parser.add_argument("--window-length", type=int, default=10)
    parser.add_argument("--minimum-confidence", type=int, default=0.2)
    args = parser.parse_args()

    access_key = str(args.access_key)
    picoinference_model_path = os.path.abspath(args.picoinference_model_path)
    picoinference_config_path = os.path.abspath(args.picoinference_config_path)
    num_threads = int(args.num_threads)
    window_length = int(args.window_length)
    minimum_confidence = float(args.minimum_confidence)

    with open(picoinference_config_path, mode="r", encoding="utf-8") as fd:
        config = json.load(fd)

    model = picoinference.create(
        access_key=access_key,
        model_path=picoinference_model_path,
        programs=["init", "cleanup", "process"],
        device=f"cpu:{num_threads}"
    )
    model.run("init", [], [])

    compute_features = Fbank(
        n_mels=60,
        left_frames=0,
        right_frames=0
    )
    mean_var_norm = InputNormalization(
        std_norm=False,
        norm_type="sentence"
    )
    num_classes = len(config["classes"])

    print(f"[ 0/{window_length:2}s] Listening...", end="\r", flush=True)

    try:
        sample_rate = 16000
        chunks = []
        for chunk in audio_stream(sample_rate):
            if len(chunks) < window_length:
                chunks.append(chunk)
                print(f"[{len(chunks):2}/{window_length:2}s]", end="\r", flush=True)
                continue

            waveform = torch.cat(chunks, dim=1)
            waveform_duration = waveform.size(1) / sample_rate
            chunks.clear()

            start_time = time.time()

            with torch.no_grad(), torch.inference_mode():
                waveform_length = torch.tensor([1.0], dtype=torch.float32)
                feats = compute_features(waveform)
                feats = mean_var_norm(feats, waveform_length)
                feats = feats.contiguous()

            inputs = [
                feats,
                torch.tensor(feats.size(1)),
            ]
            output_buffer = bytearray(1 * 1 * num_classes * 4)

            model.run(
                "process",
                [output_buffer],
                [x.detach().cpu().numpy().tobytes() for x in inputs])

            log_probabilities = torch.frombuffer(output_buffer, dtype=torch.float32).reshape(1, 1, num_classes)

            with torch.no_grad(), torch.inference_mode():
                score, index = torch.max(torch.exp(log_probabilities), dim=-1)
                label = config["classes"][int(index.item())]

            end_time = time.time()
            rtf = (end_time - start_time) / waveform_duration

            if score < minimum_confidence:
                print(f"\r[ 0/{window_length:2}s] (Language confidence below threshold) RTF={rtf:.02f}    ", end="\r", flush=True)
            else:
                print(f"\r[ 0/{window_length:2}s] {label} ({score.item():.02f}) RTF={rtf:.02f}" + " " * 20, end="\r", flush=True)
    except KeyboardInterrupt:
        pass

    model.run("cleanup", [], [])
    model.delete()

if __name__ == "__main__":
    main()