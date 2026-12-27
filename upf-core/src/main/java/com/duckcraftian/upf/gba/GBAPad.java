package com.duckcraftian.upf.gba;

import com.duckcraftian.upf.utils.input.Input;

import static org.lwjgl.sdl.SDLGamepad.*;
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

    private static int keyBit(int scancode, int bit) {
        if (Input.isKeyDown(scancode)) return bit;
        return 0;
    }

    private static int padBit(int gamepadInput, int bit, boolean trigger) {
        if (trigger) {
            if (Input.getControllerAxis(0, gamepadInput) >= 0.5f) return bit;
        } else {
            if (Input.isControllerButtonDown(0, gamepadInput)) return bit;
        }

        return 0;
    }

    public static int readKeyInput() {
        int down = 0;

        if (Input.doesPlayerExist(0)) {

            down |= padBit(SDL_GAMEPAD_BUTTON_SOUTH, BUTTON_A, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_EAST, BUTTON_B, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_NORTH, BUTTON_A, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_WEST, BUTTON_B, false);

            down |= padBit(SDL_GAMEPAD_BUTTON_DPAD_DOWN, DPAD_DOWN, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_DPAD_LEFT, DPAD_LEFT, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_DPAD_UP, DPAD_UP, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_DPAD_RIGHT, DPAD_RIGHT, false);

            down |= padBit(SDL_GAMEPAD_BUTTON_START, BUTTON_START, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_BACK, BUTTON_SELECT, false);

            down |= padBit(SDL_GAMEPAD_BUTTON_LEFT_SHOULDER, BUTTON_L, false);
            down |= padBit(SDL_GAMEPAD_BUTTON_RIGHT_SHOULDER, BUTTON_R, false);

        } else {
            down |= keyBit(SDL_SCANCODE_A, BUTTON_A);
            down |= keyBit(SDL_SCANCODE_S, BUTTON_B);
            down |= keyBit(SDL_SCANCODE_Q, BUTTON_L);
            down |= keyBit(SDL_SCANCODE_W, BUTTON_R);
            down |= keyBit(SDL_SCANCODE_RETURN, BUTTON_START);
            down |= keyBit(SDL_SCANCODE_BACKSPACE, BUTTON_SELECT);
            down |= keyBit(SDL_SCANCODE_DOWN, DPAD_DOWN);
            down |= keyBit(SDL_SCANCODE_LEFT, DPAD_LEFT);
            down |= keyBit(SDL_SCANCODE_RIGHT, DPAD_RIGHT);
            down |= keyBit(SDL_SCANCODE_UP, DPAD_UP);
        }

        return ~down & KEYS_MASK;
    }

}