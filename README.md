# FroyoGBA S40

A speed-first Game Boy Advance emulator project targeting Java ME (J2ME) phones, starting with the Nokia 2690.

## Design goal

Prioritize responsive controls and the highest achievable emulation speed on constrained hardware. Reduced visual quality is acceptable; the emulator must not pretend that skipped drawing means skipped emulation.

## Target profile

- Java ME / MIDP 2.0, CLDC 1.1-compatible source
- Nokia Series 40 keypad and small-screen Canvas
- Fixed-size primitive buffers; avoid per-frame object creation
- Software rendering, integer arithmetic where practical
- Configurable frame skipping and simplified presentation
- Optional sound, disabled by default until performance is measured

## Important emulation distinction

The GBA's emulated CPU, timers, interrupts, DMA, memory and game logic must continue to run correctly. Low-graphics mode may reduce or skip *presentation work* (for example, drawing fewer frames or using a simpler display path), but must not skip emulated CPU time or game logic. The GBA's native 240x160 frame can be scaled/cropped for the phone's 128x160 display; this is a display compromise, not a reduction in the emulated machine's internal resolution.

## Planned modules

1. MIDlet lifecycle and Nokia keypad input
2. Main loop and frame pacing
3. ARM7TDMI interpreter and memory bus
4. Timers, interrupts and DMA
5. PPU software renderer
6. Cartridge loading and save RAM
7. Profiling and device-specific tuning

## Current status

Initial J2ME application shell only. This is not yet a functioning GBA emulator. The CPU, PPU, cartridge and audio cores still need to be implemented and tested.

## Build

Import the source into a Java ME / MIDP 2.0 project configured for CLDC 1.1, then build the JAR and JAD with a compatible Java ME SDK. Device testing is essential; desktop emulator performance is not representative of a Nokia 2690.
