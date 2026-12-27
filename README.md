# FroyoGBA S40

A speed-first Java ME Game Boy Advance emulator project targeting the Nokia 2690. The project favors small primitive buffers, integer rendering and reduced presentation work over visual effects.

> **Status: experimental bring-up.** This is not yet a complete or game-compatible GBA emulator. The CPU, PPU, BIOS and timing implementations are partial. The phone-targeted JAR has not yet been tested on a Nokia 2690.

## Current implementation

- MIDP 2.0 / CLDC 1.1 MIDlet lifecycle and keypad mapping.
- GBA memory backing for EWRAM, IWRAM, IO, palette RAM, VRAM, OAM, ROM and SRAM, including common memory mirrors and selected write semantics.
- ARM7TDMI interpreter subset: condition codes, ARM data processing, branches, basic single transfers, block transfers, multiply, halfword transfers and several common Thumb arithmetic/load-store/stack operations.
- HLE BIOS subset: RegisterRamReset, Halt/Stop placeholders, IntrWait flag clearing, Div/DivArm, Sqrt, CpuSet and CpuFastSet.
- PPU bitmap modes 3/4/5, text BG0 in modes 0/1, and basic non-affine sprites.
- Scanline progression, timer prescalers, pending IRQ flags, immediate/VBlank/HBlank DMA foundations.
- Alternate-frame PPU render skipping while CPU/timer stepping continues, plus an on-device FPS and unsupported-instruction overlay.
- MIDP RMS-backed 32 KiB SRAM persistence.
- Optional bundled ROM loading from `/game.gba` (up to 8 MiB). No ROM is included.
- CI compile check and core tests; separate script for a real Java ME SDK build and preverification.

## Important limitations

The CPU is **not** a complete ARM7TDMI implementation. It still lacks many ARM/Thumb encodings, full CPSR/SPSR and banked-register behavior, accurate condition flags, precise pipeline behavior and CPU IRQ exception delivery.

The scheduler receives an estimated cycle count (currently four cycles per interpreted instruction in the machine frame loop), not exact per-opcode cycle costs. Timers, DMA and interrupt flags therefore remain approximate. Pending IRQ flags are set, but the CPU does not yet enter the IRQ exception handler.

The PPU is incomplete: only BG0 text tiles are supported, and affine backgrounds, additional BG layers, windows, blending, mosaic, affine objects and many sprite rules are not implemented. Sprite priority behavior is simplified. Sound, EEPROM and Flash cartridge saves, BIOS boot sequencing, cartridge wait states and broad compatibility are also unfinished.

Do not interpret a successful Java build or the current test suite as proof that commercial games will run.

## ROM loading

No game ROM is included. For local development, place a legally obtained ROM at `resources/game.gba` before running the device build script. The script adds it to the JAR as `/game.gba`. The loader has an 8 MiB limit; the ROM is loaded fully into memory, which may be too expensive for the Nokia 2690. A streaming file browser is not implemented.

## Key mapping

- D-pad: directions
- Center / FIRE: A
- `5`: B
- `1`: Select
- `3`: Start
- `7`: L
- `9`: R

Mappings may need adjustment for the actual handset.

## Build and test

### CI / desktop compile check

Run `mvn clean test package`. GitHub Actions runs this on pushes and pull requests. The uploaded Maven JAR is a **compile-check artifact**, compiled against MicroEmulator API stubs; it is not a preverified Nokia install package.

### Nokia / Java ME device package

Install a Java ME SDK or Wireless Toolkit that supplies `lib/cldcapi11.jar`, `lib/midpapi20.jar` and `bin/preverify`. Use JDK 8 and run:

```sh
WTK_HOME=/path/to/your/java-me-sdk sh tools/build-device.sh
```

The device build script compiles to the old Java bytecode target, runs CLDC preverification, and creates `build/device/FroyoGBA.jar` plus a matching JAD. SDK layouts differ; adjust `WTK_HOME` or set `PREVERIFY`, `JAVAC` and `JAR` if needed.

## Work remaining

1. Finish ARM7TDMI semantics and per-instruction cycle costs; implement IRQ exception delivery and remaining BIOS services.
2. Complete BIOS/HLE behavior and proper reset/interrupt waits.
3. Validate scanline timing, timers, DMA, interrupts, memory bus wait states and cartridge timing against known test ROMs.
4. Implement all GBA backgrounds, affine modes, windows, blending and complete sprite behavior.
5. Complete EEPROM/Flash save emulation and persistence; SRAM marker detection and per-cartridge RMS persistence are implemented.
6. Profile on the actual Nokia 2690, then tune instruction budget, frame skipping, allocation and ROM memory strategy.
7. Produce a preverified device JAR with a real Java ME SDK and test installation, controls, stability and performance on hardware.

The GBA CPU being emulated is ARM7TDMI. The Nokia 2690 host processor is separate from the emulated CPU.
