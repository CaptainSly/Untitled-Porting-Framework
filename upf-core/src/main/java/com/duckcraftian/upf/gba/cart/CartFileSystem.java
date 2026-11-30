package com.duckcraftian.upf.gba.cart;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.gba.GBABios;
import com.duckcraftian.upf.impl.IDisposable;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.MessageDigest;

import static com.duckcraftian.upf.gba.GBA.ROM_ADDRESS_MASK;
import static com.duckcraftian.upf.system.DataTypeHelper.u32LE;
import static com.duckcraftian.upf.system.DataTypeHelper.u8;
import static com.duckcraftian.upf.system.Utils.toHex;

public class CartFileSystem implements IDisposable {

    private final GBALoader cart;

    public CartFileSystem(String cartName) throws IOException, URISyntaxException {
        this(UPF.getEngineFolder("data").resolve(cartName));
    }

    public CartFileSystem(Path cartPath) throws IOException, URISyntaxException {
        cart = new GBALoader(cartPath);
    }

    public String hash(MessageDigest digest) throws IOException {
        byte[] all = cart.read(0, (int) cart.getTotalLength());
        digest.update(all);
        return toHex(digest.digest());
    }

    public byte[] read(long offset, int length) throws IOException {
        return cart.read(offset, length);
    }

    public long toOffset(long pointer) {
        return pointer & ROM_ADDRESS_MASK;
    }

    public long readPointer(long offset) throws IOException {
        byte[] bytes = cart.read(offset, 4);
        long pointer = u32LE(bytes, 0);
        return toOffset(pointer);
    }

    public byte[] readLZ77(long offset) throws IOException {
        byte[] header = read(offset, 4);
        int size = u8(header, 1) | (u8(header, 2) << 8) | (u8(header, 3) << 16);
        int worst = 4 + size + (size + 7) / 8;
        int length = Math.min(worst, (int) (getTotalLength() - offset));
        byte[] source = read(offset, length);
        return GBABios.lz77(source, 0);
    }

    public long getTotalLength() {
        return cart.getTotalLength();
    }

    @Override
    public void onDispose() {
        cart.onDispose();
    }
}