# ExoForge

Experimental interoperability layer between native Rust clients and modded Minecraft servers. Initial target: an existing Minecraft 1.20.1 Forge 47.x world with Create and Immersive Engineering; NeoForge 1.21.1 is a separate target, not a compatible drop-in replacement.

**Status: R001 offline registry snapshot prototype. No playable Forge/NeoForge connection yet. No Pomme fork or patch yet.**

## Strategy

Keep authoritative Java server mods intact. Build an independent client bridge with runtime registry negotiation, resource/model resolution, chunk palette decoding, then block-entity and moving-assembly adapters. Never claim an unsupported client mod is present to bypass the loader's handshake. Unmodified Java client mods cannot run natively in Rust; client-side algorithms, renderers, menus and events need compatible adapters or a deliberately isolated JVM compatibility layer.

| Gate | Scope | Status |
| --- | --- | --- |
| R001 | Versioned registry snapshot, cross-language codec, asset inventory | Python and standalone Java test; Rust CI pending |
| R002 | Build actual loader adapters, export runtime IDs on server | Source candidates only |
| R003 | FML/NeoForge negotiation and custom channel versioning | Planned |
| R004 | Dynamic IDs preserved through Pomme relay and chunk mesh pipeline | Planned |
| R005 | Create static blocks, material and multipart model handling | Planned |
| R006 | Moving contraptions, block entities, GUI and input | Planned |

## Code

- `rust/`: dependency-free Rust snapshot reader (build with Cargo).
- `java/common/`: standalone Java 17 snapshot writer.
- `java/game/`, `java/forge/`, `java/neoforge/`: loader adapter source candidates; no MDK build or in-game tests yet. Use one loader entrypoint, not both.
- `tools/registry.py`: reference codec and local mod-JAR asset declaration inventory. Does not infer runtime IDs or copy mod assets.
- `tests/synthetic.rbr`: synthetic example fixture. The numeric IDs are fictional.

## RBR1 wire/file format

Big endian: four ASCII bytes RBR1, u32 entry count, then repeated u32 state ID, u16 UTF-8 byte length, canonical resource key. E.g. `example:machine[active=true,facing=north]`. The server writes state IDs from the actual running registry, never from client guesses. A snapshot is scoped to that server/modpack session; never reuse IDs across mismatched registry snapshots. Bound size to 64 MiB, count to 1,000,000, and key length to 4096 bytes; reject duplicate IDs/keys and trailing bytes.

This format is **not** Forge's handshake protocol. An authenticated, versioned transport and registry digest still need to be developed.

## Test

```sh
python3 -m unittest discover -s tests -v
java java/common/SnapshotCodec.java /tmp/exoforge.rbr
cmp /tmp/exoforge.rbr tests/synthetic.rbr
cargo test --manifest-path rust/Cargo.toml
cargo run --manifest-path rust/Cargo.toml -- /tmp/exoforge.rbr
```

## Upstream / license

Pomme architecture reference: https://github.com/PommeMC/Client (GPL-3.0-or-later).
NeoForge networking reference: https://docs.neoforged.net/docs/1.21.1/networking/payload/
ExoForge is independently authored interoperability code, GPL-3.0-or-later. No Mojang code, assets, third-party JARs, credentials, or Pomme source are included. Minecraft, Forge, NeoForge, and Pomme are separate upstream projects; ExoForge is not affiliated with them.
