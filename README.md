# FroyoGBA S40

A speed-first Game Boy Advance emulator for Java ME phones, initially targeting the Nokia 2690.

## Design target

- MIDP 2.0 / CLDC 1.1 source compatibility.
- Keep the UI and emulator core small; use fixed-size primitive buffers.
- Prefer software rendering and integer operations.
- Optional sound is deferred until the CPU, memory and PPU are stable.
- Frame skipping may reduce drawing work only; emulated hardware time must continue.

## Current implementation

- MIDlet lifecycle and keypad adapter.
- Compact GBA key state (GbaInput).
- Initial memory map for EWRAM, IWRAM, IO, palette RAM, VRAM, OAM, ROM and SRAM.
- Bitmap PPU modes 3, 4 and 5.
- ARM7TDMI interpreter foundation: condition codes, basic ARM data processing, branches and a small Thumb subset.
- Main loop and 240x160 to phone-sized nearest-neighbor presentation.
- Optional classpath ROM loader for /game.gba (maximum 8 MiB).

## Important status: work in progress

This is **not yet a complete or playable GBA emulator**. The ARM/Thumb interpreter does not implement the full instruction set, the memory bus lacks hardware timing and many IO side effects, and the PPU currently supports only bitmap modes 3/4/5. BIOS/HLE, scanline timing, timers, interrupts, DMA, tile modes, sprites, audio, cartridge save types, and broad game compatibility remain unfinished.

The current frame instruction budget is a bring-up placeholder, not a cycle-accurate GBA scheduler. Do not interpret the current screen output as compatibility with arbitrary games.

## ROM loading

No game ROM is included. If you own a legally obtained GBA ROM and your Java ME build tool supports application resources, place a test image named game.gba at the JAR resource root. The current loader accepts files up to 8 MiB; larger cartridges are rejected. This resource-loading path is a development convenience, not a good final solution for memory-constrained hardware. A streaming JSR-75 file browser and save-file handling are future work, subject to device API support.

## Key mapping

- D-pad: GBA directions
- Center / FIRE: A
- 5: B
- 1: Select
- 3: Start
- 7: L
- 9: R

Phone key mappings vary by device and may need adjustment.

## Build

Compile src/ against MIDP 2.0 and CLDC 1.1 libraries using a Java ME SDK or compatible toolchain. Package META-INF/MANIFEST.MF, FroyoGBA.jad, and the compiled classes into the MIDlet suite. Add game.gba only for local testing with a legally obtained ROM.

## Performance work still required

1. Complete ARM7TDMI ARM and Thumb decoding and correct PC/flag semantics.
2. Implement BIOS/HLE and SWI behavior.
3. Add cycle accounting, scanline scheduler, timers, IRQ and DMA.
4. Implement tile backgrounds, windows, blending and sprites.
5. Add cartridge save detection and persistent storage.
6. Profile on the actual Nokia 2690; desktop results are not representative.

The GBA CPU is ARM7TDMI. The Nokia 2690 host CPU is a separate platform and does not change the CPU architecture being emulated.
