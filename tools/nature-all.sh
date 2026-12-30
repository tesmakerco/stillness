#!/usr/bin/bash
# tools/nature-all.sh RECORDINGS OUTDIR   The seven nature sounds, from the recordings named in CREDITS.md.
set -euo pipefail
in=$1 out=$2; cd "$(dirname "$0")"
f="aresample=48000:resampler=soxr:precision=28,highpass=f=70,highpass=f=70,bass=g=-9:f=160,treble=g=2:f=3000"
ffmpeg -v error -y -ss 2 -t 79 -i "$in/fire.flac" -ss 26 -t 68 -i "$in/fire2.flac" \
  -filter_complex "[0]$f[a];[1]$f,volume=3dB[b];[a][b]acrossfade=d=7:c1=qsin:c2=qsin" -c:a pcm_f32le "$in/fireAB.wav"
./nature.sh "$in/fireAB.wav"  "$out/fireplace.flac"      2 136  7 -26 14
./nature.sh "$in/rainC.wav"   "$out/gentle_rain.flac"  400 170  8 -25 15 "highpass=f=70,equalizer=f=250:t=o:w=1.5:g=-3"
./nature.sh "$in/crickT.flac" "$out/night_crickets.flac" 63 105 10 -29 14 "highpass=f=200,highpass=f=200,equalizer=f=3900:t=o:w=1.2:g=-4,lowpass=f=11000"
./nature.sh "$in/brook.flac"  "$out/forest_stream.flac"  8 140 10 -25 14 "highpass=f=160,highpass=f=160,equalizer=f=3500:t=o:w=2:g=-2"
./nature.sh "$in/sea1.flac"   "$out/ocean_waves.flac"    3 151  9 -24 16 "highpass=f=45,equalizer=f=180:t=o:w=1.5:g=-2"
./nature.sh "$in/fall.flac"   "$out/waterfall.flac"      8 180 10 -26 13 "highpass=f=70,equalizer=f=200:t=o:w=1.5:g=-3"
./nature.sh "$in/dawnA.flac"  "$out/dawn_birds.flac"      26 180 10 -27 15 "highpass=f=250,highpass=f=250,lowpass=f=12000"
