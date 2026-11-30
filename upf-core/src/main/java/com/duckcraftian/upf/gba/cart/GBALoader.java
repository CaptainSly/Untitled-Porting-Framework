package com.duckcraftian.upf.gba.cart;

import com.duckcraftian.upf.gba.cart.exceptions.NotGBARomException;
import com.duckcraftian.upf.impl.IDisposable;
import com.duckcraftian.upf.system.FileUtils;
import org.tinylog.Logger;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.URISyntaxException;
import java.nio.file.Path;

import static com.duckcraftian.upf.gba.cart.GBAConstants.*;
import static com.duckcraftian.upf.system.DataTypeHelper.u8;

public class GBALoader implements IDisposable {

    private RandomAccessFile cart;
    private long totalLength;

    public GBALoader(Path cartFile) throws IOException, URISyntaxException {
        open(cartFile);
        setup();
    }

    private void open(Path cartName) throws IOException, URISyntaxException {
        cart = new RandomAccessFile(FileUtils.resolveAssetFile(cartName + ".gba"), "r");
    }

    private void setup() throws IOException {
        totalLength = cart.length();
        if (totalLength < HEADER_SIZE) {
            cart.close();
            throw new NotGBARomException("Too Small for a GBA Header: " + totalLength);
        }

        byte[] header = read(0, HEADER_SIZE);
        if (u8(header, FIXED_OFFSET) != FIXED_VALUE) {
            cart.close();
            throw new NotGBARomException("Fixed Byte is NOT 0x96");
        }

        int sum = 0;
        for (int i = CHECK_START; i <= CHECK_END; i++)
            sum += u8(header, i);

        int computed = (0 - (0x19 + sum)) & 0xFF;
        int stored = u8(header, COMPLEMENT_OFFSET);
        Logger.debug("GBA Setup | Total Length: " + totalLength + ", Header Offset: " + u8(header, FIXED_OFFSET) + ", Computed: " + computed + ", Stored: " + stored);

        if (computed != stored) {
            cart.close();
            throw new NotGBARomException("Header Checksum Mismatch");
        }
    }


    public byte[] read(long offset, int length) throws IOException {
        if (offset < 0 || offset + length > totalLength) {
            throw new IllegalArgumentException("Offset can not be less than 0, or the offset + length can not be greater than total Length. Offset: " + offset + ", length: " + length + ", totalLength: " + totalLength);
        }

        byte[] bytes = new byte[length];
        cart.seek(offset);
        cart.readFully(bytes);
        return bytes;
    }

    public long getTotalLength() {
        return totalLength;
    }

    @Override
    public void onDispose() {

        if (cart != null) {
            try {
                cart.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}