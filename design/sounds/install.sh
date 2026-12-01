#!/bin/sh
# Encodes the sound masters (WAV, made by generate.py) as Ogg Vorbis into the app (res/raw).
# Android plays Ogg Vorbis in SoundPool and MediaPlayer; it is about a fifth of the size, with no audible difference.
# Usage, from the repository root: sh design/sounds/install.sh
set -e
for set in bell beep marimba; do
  for kind in tick start end; do
    rm -f "app/src/main/res/raw/${set}_${kind}.wav"
    ffmpeg -loglevel error -y -i "design/sounds/$set/$kind.wav" -c:a libvorbis -q:a 6 "app/src/main/res/raw/${set}_${kind}.ogg"
  done
done
