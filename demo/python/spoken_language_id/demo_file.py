import argparse
import os
import time

import picoinference
import torch
import torchaudio
from huggingface_hub import snapshot_download
from speechbrain.inference.classifiers import EncoderClassifier


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--speechbrain-model-name", type=str, default="speechbrain/lang-id-voxlingua107-ecapa")
    parser.add_argument("--speechbrain-model-folder", type=str, default=None)
    parser.add_argument("--access-key", type=str, required=True)
    parser.add_argument("--picoinference-model-path", type=str, required=True)
    parser.add_argument("--audio-path", type=str, required=True)
    parser.add_argument("--num-threads", type=int, default=1)
    args = parser.parse_args()

    speechbrain_model_name = str(args.speechbrain_model_name)
    speechbrain_model_folder = os.path.abspath(args.speechbrain_model_folder) if args.speechbrain_model_folder is not None else None
    access_key = str(args.access_key)
    picoinference_model_path = os.path.abspath(args.picoinference_model_path)
    audio_path = os.path.abspath(args.audio_path)
    num_threads = int(args.num_threads)

    torch.set_num_threads(num_threads)
    torch.set_num_interop_threads(1)

    if speechbrain_model_folder is None:
        speechbrain_model_folder = snapshot_download(
            repo_id=speechbrain_model_name
        )
    speechbrain_model = EncoderClassifier.from_hparams(
        source=speechbrain_model_folder,
        savedir=speechbrain_model_folder,
        overrides={"pretrained_path": speechbrain_model_folder},
        run_opts={"device": "cpu"},
    )
    speechbrain_model.eval()

    picoinference_model = picoinference.create(
        access_key=access_key,
        model_path=picoinference_model_path,
        programs=["init", "cleanup", "process"],
        device=f"cpu:{num_threads}"
    )
    picoinference_model.run("init", [], [])

    speechbrain_embedding_size_bytes = os.path.getsize(os.path.join(speechbrain_model_folder, "embedding_model.ckpt"))
    speechbrain_classifier_size_bytes = os.path.getsize(os.path.join(speechbrain_model_folder, "classifier.ckpt"))
    speechbrain_model_size = (speechbrain_embedding_size_bytes + speechbrain_classifier_size_bytes) / 1024 / 1024
    picoinference_model_size = os.path.getsize(picoinference_model_path) / 1024 / 1024

    label_encoder = speechbrain_model.hparams.label_encoder
    num_classes = len(label_encoder)

    waveform, sample_rate = torchaudio.load(audio_path)
    waveform_duration = waveform.size(1) / sample_rate

    with torch.no_grad(), torch.inference_mode():
        waveform_length = torch.tensor([1.0], dtype=torch.float32)
        feats = speechbrain_model.mods.compute_features(waveform)
        feats = speechbrain_model.mods.mean_var_norm(feats, waveform_length)
        feats = feats.contiguous()

    speechbrain_start_time = time.time()

    with torch.no_grad(), torch.inference_mode():
        embeddings = speechbrain_model.mods.embedding_model(feats)
        speechbrain_log_probabilities = speechbrain_model.mods.classifier(embeddings)

    speechbrain_end_time = time.time()

    picoinference_start_time = time.time()

    inputs = [
        feats,
        torch.tensor(feats.size(1)),
    ]
    output_buffer = bytearray(1 * 1 * num_classes * 4)

    picoinference_model.run(
        "process",
        [output_buffer],
        [x.detach().cpu().numpy().tobytes() for x in inputs])

    picoinference_log_probabilities = torch.frombuffer(output_buffer, dtype=torch.float32).reshape(1, 1, num_classes)

    picoinference_end_time = time.time()

    with torch.no_grad(), torch.inference_mode():
        speechbrain_score, speechbrain_index = torch.max(torch.exp(speechbrain_log_probabilities), dim=-1)
        picoinference_score, picoinference_index = torch.max(torch.exp(picoinference_log_probabilities), dim=-1)
        speechbrain_label = label_encoder.decode_ndim(int(speechbrain_index.item()))
        picoinference_label = label_encoder.decode_ndim(int(picoinference_index.item()))

    picoinference_model.run("cleanup", [], [])
    picoinference_model.delete()

    speechbrain_rtf = (speechbrain_end_time - speechbrain_start_time) / waveform_duration
    picoinference_rtf = (picoinference_end_time - picoinference_start_time) / waveform_duration

    print( "|---------------------------------------------------------------------|")
    print(f"|   Model Name  | Detected Language | Confidence |  RTF  | Model Size |")
    print( "|-----------------------------------|------------|-------|------------|")
    print(f"|  SpeechBrain  | {speechbrain_label:^17} | {speechbrain_score.item():^10.02f} | {speechbrain_rtf:.03f} | {speechbrain_model_size:7.0f}MiB |")
    print(f"| picoInference | {picoinference_label:^17} | {picoinference_score.item():^10.02f} | {picoinference_rtf:.03f} | {picoinference_model_size:7.0f}MiB |")
    print( "|---------------------------------------------------------------------|")


if __name__ == "__main__":
    main()