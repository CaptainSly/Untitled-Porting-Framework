package com.duckcraftian.upf.gba;

import com.duckcraftian.upf.utils.input.Input;

import static org.lwjgl.sdl.SDLScancode.*;

public class GBAPad {

    public static final int BUTTON_A = 0x001;
    public static final int BUTTON_B = 0x002;
    public static final int BUTTON_SELECT = 0x004;
    public static final int BUTTON_START = 0x008;

    public static final int DPAD_RIGHT = 0x010;
    public static final int DPAD_LEFT = 0x020;
    public static final int DPAD_UP = 0x040;
    public static final int DPAD_DOWN = 0x080;

    public static final int DPAD_ANY = DPAD_RIGHT | DPAD_LEFT | DPAD_UP | DPAD_DOWN;

    public static final int BUTTON_R = 0x100;
    public static final int BUTTON_L = 0x200;

    public static final int KEYS_MASK = 0x3FF;

    private static int bitIfDown(int scancode, int bit) {
        if (Input.isKeyDown(scancode)) return bit;
        return 0;
    }

    public static int readKeyInput() {
        int down = 0;

        down |= bitIfDown(SDL_SCANCODE_A, BUTTON_A);
        down |= bitIfDown(SDL_SCANCODE_S, BUTTON_B);
        down |= bitIfDown(SDL_SCANCODE_Q, BUTTON_L);
        down |= bitIfDown(SDL_SCANCODE_W, BUTTON_R);
        down |= bitIfDown(SDL_SCANCODE_RETURN, BUTTON_START);
        down |= bitIfDown(SDL_SCANCODE_BACKSPACE, BUTTON_SELECT);
        down |= bitIfDown(SDL_SCANCODE_DOWN, DPAD_DOWN);
        down |= bitIfDown(SDL_SCANCODE_LEFT, DPAD_LEFT);
        down |= bitIfDown(SDL_SCANCODE_RIGHT, DPAD_RIGHT);
        down |= bitIfDown(SDL_SCANCODE_UP, DPAD_UP);

        return ~down & KEYS_MASK;
    }

}