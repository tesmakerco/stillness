#!/usr/bin/bash
# tools/make-scenes.sh RENDER-BINARY OUTDIR NAME... Renders loops in 10-bit colour at 60 frames a second.
# The quality is set high because slow gradients show blocks on a big screen long before detail does.
set -euo pipefail
cd "$(dirname "$0")/shaders"
render=$1 out=$2; shift 2
for name in "$@"; do
  case $name in silk) w=2560 h=1440 n=5400;; breath) w=2560 h=1440 n=3600;; *) w=3840 h=2160 n=3600;; esac
  nice "$render" $name.frag $w $h $n | nice ffmpeg -v error -y -f rawvideo -pix_fmt rgb48le -s ${w}x$h -r 60 -i - \
    -vf "scale=out_color_matrix=bt709:out_range=tv,format=yuv420p10le" -colorspace bt709 -color_primaries bt709 -color_trc bt709 -color_range tv \
    -c:v libx265 -preset medium -crf 8 -tag:v hvc1 -movflags +faststart \
    -x265-params "log-level=error:bframes=0:keyint=120:open-gop=0:level-idc=5.1:high-tier=0:vbv-maxrate=40000:vbv-bufsize=40000:deblock=1,1:rskip=0:aq-mode=3:colorprim=bt709:transfer=bt709:colormatrix=bt709" "$out/$name.mp4"
done
