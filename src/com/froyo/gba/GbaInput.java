package com.froyo.gba;

/** GBA KEYINPUT bits: zero means pressed. */
public final class GbaInput {
    public static final int A=1, B=2, SELECT=4, START=8;
    public static final int RIGHT=16, LEFT=32, UP=64, DOWN=128;
    public static final int R=256, L=512;
    private int pressed;
    public void press(int mask) { pressed |= mask; }
    public void release(int mask) { pressed &= ~mask; }
    public int readKeyInput() { return (~pressed) & 0x03ff; }
    public boolean isPressed(int mask) { return (pressed & mask) != 0; }
}
