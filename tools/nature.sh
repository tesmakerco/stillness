#!/usr/bin/bash
# tools/nature.sh IN OUT.flac START LENGTH JOIN LEVEL [PEAK] [FILTERS]   Turns a recording into a loop with no audible join.
# Takes LENGTH seconds from START, lays the last JOIN seconds over the first with an equal-power fade, and sets the
# loudness to LEVEL LUFS, with sharp peaks held to PEAK dB above that (18). The filters run before the join, so nothing starts afresh at it.
set -euo pipefail
in=$1 out=$2 start=$3 len=$4 join=$5 level=$6 peak=${7:-18} extra=${8:-anull}
tmp=$(mktemp -d); trap 'rm -rf "$tmp"' EXIT
lead=2 # filters settle in this much before the start
ffmpeg -v error -ss "$(awk "BEGIN{print $start-$lead}")" -t "$(awk "BEGIN{print $len+$lead}")" -i "$in" \
  -af "aresample=48000:resampler=soxr:precision=28,highpass=f=35:poles=2,$extra,atrim=start=$lead,asetpts=PTS-STARTPTS" -c:a pcm_f32le "$tmp/a.wav"
ffmpeg -v error -i "$tmp/a.wav" -filter_complex "asplit=3[a][b][c];
  [a]atrim=start=$(awk "BEGIN{print $len-$join}"):end=$len,asetpts=PTS-STARTPTS,afade=t=out:d=$join:curve=qsin[tail];
  [b]atrim=end=$join,asetpts=PTS-STARTPTS,afade=t=in:d=$join:curve=qsin[head];
  [tail][head]amix=inputs=2:normalize=0:duration=shortest[x];
  [c]atrim=start=$join:end=$(awk "BEGIN{print $len-$join}"),asetpts=PTS-STARTPTS[body];
  [x][body]concat=n=2:v=0:a=1" -c:a pcm_f32le "$tmp/b.wav"
now=$(ffmpeg -nostats -i "$tmp/b.wav" -af ebur128 -f null - 2>&1 | awk '/^ *I:/{v=$2} END{print v}')
gain=$(awk "BEGIN{print $level-($now)}")
# Three times round through the limiter, keeping the middle, so its memory joins up as well.
ffmpeg -v error -stream_loop 2 -i "$tmp/b.wav" -af "volume=${gain}dB,alimiter=limit=$(awk "BEGIN{l=($level+$peak)/20; if(l>-.075)l=-.075; print 10^l}"):attack=4:release=120:level=0:latency=1" -c:a pcm_f32le "$tmp/c.wav"
n=$(ffprobe -v error -show_entries stream=duration_ts -of csv=p=0 "$tmp/b.wav")
ffmpeg -v error -y -i "$tmp/c.wav" -af "atrim=start_sample=$n:end_sample=$((2*n)),asetpts=PTS-STARTPTS,aresample=osf=s16:dither_method=triangular" -compression_level 8 "$out"
echo "$(basename "$out") was $now LUFS, gain $gain dB, $(awk "BEGIN{print $n/48000}") s"
