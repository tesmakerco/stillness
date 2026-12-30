# Where everything comes from

- The six pieces of music and the bells are made by `tools/music.c`.
- The seven nature sounds are recordings, trimmed, filtered and looped by `tools/nature-all.sh`. The names in brackets are its input files. Those from archive.org are in the Radio Aporee collection and marked public domain by the people who made them:
  - Fireplace: "944 fireplace hiss and crackling" and "945 fireplace close-up (hiss)", Piotrek Zyla, https://archive.org/details/aporee_60408_69385 and https://archive.org/details/aporee_60408_69386 (`fire`, `fire2`)
  - Forest stream: "(887) Mountain brook", Piotrek Zyla, https://archive.org/details/aporee_55628_63588 (`brook`)
  - Ocean waves: "AMB_LANCOYEN_OCEAN_WAVES_ROCKS_CLOSE_2", henry.yohann, https://archive.org/details/aporee_58002_66467 (`sea1`)
  - Waterfall: "Swindale - Waterfall (two close mics)", Justin Bennett, https://archive.org/details/aporee_64815_74846 (`fall`)
  - Night crickets: "AMBInsc_USA_TEXAS_KILLEEN_NIGHT_CRICKETS_1", henry.yohann, https://archive.org/details/aporee_65622_75786 (`crickT`)
  - Dawn birds: "Dawn Chorus in a Forest", peterjnichols, https://archive.org/details/aporee_70023_81561 (`dawnA`)
  - Gentle rain: "Calm rain", Zuvji, https://commons.wikimedia.org/wiki/File:Calm_rain.wav, CC BY-SA 4.0 (https://creativecommons.org/licenses/by-sa/4.0/). The looped version here, `gentle_rain.flac`, is under the same licence (`rainC`)
- Golden light, Sunset sea and Northern lights are rendered by `tools/scenes.c` and `tools/make-videos.sh`.
- Flowing colour, Breathing light, Under the sea and Misty mountains: `tools/shaders/`, drawn by `tools/render.c` and `tools/make-scenes.sh`.
- Fireplace: "Fantastic-fireplace-fire-chimney-hearth- background - texture - motion graphics - free video library", Wikimedia Commons, CC BY 3.0 (https://creativecommons.org/licenses/by/3.0/). Trimmed, steadied, recoloured slightly and looped. By "free video library" (YouTube), https://commons.wikimedia.org/wiki/File:Fantastic-fireplace-fire-chimney-hearth-_background_-_texture_-_motion_graphics_-_free_video_library.webm
- Lettering: Adwaita Sans, which is based on Inter. SIL Open Font License (`FONT-LICENSE`).
