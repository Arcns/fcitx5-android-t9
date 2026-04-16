# Rime-ice Snapshot

- Upstream: <https://github.com/iDvel/rime-ice>
- Snapshot commit: `ec9fcfc1da840902373c73ca82aa505d7bab2bdf`
- Snapshot date: `2026-04-06T09:48:58Z`

## Stage 1 shipped schemas

- `rime_ice`
- `double_pinyin`

## Stage 1 keeps

- Shared configuration used by the shipped schemas, including `default.yaml`, `punctuation.yaml`, `symbols*.yaml`, and `key_bindings.yaml`
- Schema and table files required by `rime_ice` and `double_pinyin`, including `melt_eng`, `radical_pinyin`, `cn_en`, `custom_phrase`, `emoji`, and their supporting dictionaries
- Lua helpers used by the shipped schemas, including the date, lunar, UUID, Unicode, calculator, spelling, filter, and helper scripts already present in this snapshot

## Stage 1 excludes

- `t9.schema.yaml`
- `lua/t9_preedit.lua`
- Any nine-key only schema, patch, or asset
- `cn_dicts/tencent.dict.yaml` and other optional large corpora that are not required to boot the stage 1 mobile default path
- `luna_pinyin*`
- `luna_quanpin.schema.yaml`
- `stroke*`
- Any other legacy schema that is not required by the stage 1 shipped schemas

## Repository convergence notes

- `plugin/rime/src/main/cpp/rime-data/` is the only hand-edited source of truth for shared Rime data in stage 1.
- The stage 1 source tree keeps the upstream-style `lua/`, `opencc/`, `cn_dicts/`, and `en_dicts/` subdirectories so Lua module lookup, OpenCC config lookup, and dictionary imports resolve without local remapping.
- `plugin/rime/src/main/assets/usr/share/rime-data/` is a build mirror and should converge to the same stage 1 file set after `plugin:rime` is assembled.
- `plugin/rime/src/main/cpp/CMakeLists.txt` now installs the `rime-data/` directory directly instead of maintaining a handwritten file list.
- The previous `rime-luna-pinyin` and `rime-stroke` resource bundles are intentionally out of scope for stage 1 and should not be reintroduced through this snapshot.

## Stage 2 additions

- Added shipped schema:
  - `t9`
- Added stage 2 Lua processor:
  - `lua/fcitx5_t9_processor.lua`

## Stage 2 exclusions

- `lua/t9_preedit.lua` as the target implementation
- `others/Hamster/*` runtime assets
- `melt_eng.custom.yaml`
- stage 3 specific frontend state files
