#!/usr/bin/bash
# tools/make-videos.sh SCENES-BINARY CLIPS-FOLDER OUTDIR. Clips and their credits: CREDITS.md
set -euo pipefail
scenes=$1 clips=$2 out=$3
x264=(-an -c:v libx264 -preset medium -profile:v high -level 4.1 -pix_fmt yuv420p -bf 0 -g 60 -maxrate 16M -bufsize 20M -r 30 -movflags +faststart -map_metadata -1 -y)
for name in sea aurora glow; do
  [[ -z ${only:-} || $only == $name ]] || continue
  "$scenes" $name | ffmpeg -v error -f rawvideo -pix_fmt rgb24 -s 1920x1080 -r 30 -i - "${x264[@]}" -crf 19 "$out/$name.mp4"
done
# Real footage: held steady, then the end is dissolved into the start so the loop has no jump.
loop() { # name file start length fade look slow-down
  [[ -z ${only:-} || $only == "$1" ]] || return 0
  local tr slow end; tr=$(mktemp)
  slow="setpts=$7*(PTS-STARTPTS),minterpolate=fps=30:mi_mode=blend,scale=1920:1080" # blending frames gives silky water
  end=$(awk "BEGIN{print $4*$7-2*$5-0.2}")
  ffmpeg -v error -ss "$3" -t "$4" -i "$clips/$2" -an -vf "$slow,vidstabdetect=shakiness=8:accuracy=15:tripod=1:result=$tr" -f null -
  ffmpeg -v error -ss "$3" -t "$4" -i "$clips/$2" -an -filter_complex \
   "$slow,vidstabtransform=input=$tr:tripod=1:optzoom=0:crop=black:interpol=bicubic,$6,format=yuv420p,split[a][b];[a]trim=start=$5,setpts=PTS-STARTPTS,fps=30[m];[b]trim=end=$5,setpts=PTS-STARTPTS,fps=30[h];[m][h]xfade=transition=fade:duration=$5:offset=$end" \
   "${x264[@]}" -crf 20 "$out/$1.mp4"
  rm -f "$tr"
}
loop fire c3.webm 2 26 2 "eq=brightness=-0.02:saturation=0.8" 1
