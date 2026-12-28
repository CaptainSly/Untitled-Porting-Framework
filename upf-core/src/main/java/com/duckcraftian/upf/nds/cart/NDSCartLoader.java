package com.duckcraftian.upf.nds.cart;

import com.duckcraftian.upf.console.RomLoader;
import com.duckcraftian.upf.nds.cart.exceptions.NotNDSRomException;
import com.duckcraftian.upf.system.FileUtils;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.URISyntaxException;
import java.nio.file.Path;

import static com.duckcraftian.upf.nds.NDS.*;
import static com.duckcraftian.upf.system.DataTypeHelper.u16LE;

public class NDSCartLoader implements RomLoader {

    private RandomAccessFile cart;
    private long totalLength;

    public NDSCartLoader(Path cart) throws IOException, URISyntaxException {
        open(cart);
        setup();
    }

    private void open(Path cartName) throws IOException, URISyntaxException {
        cart = new RandomAccessFile(FileUtils.resolveAssetFile(cartName + ".nds"), "r");
    }

    private void setup() throws IOException {
        totalLength = cart.length();
        if (totalLength < HEADER_SIZE) {
            cart.close();
            throw new NotNDSRomException("Header is too small. Received " + totalLength + ", Wanted " + HEADER_SIZE);
        }

        byte[] header = read(0, HEADER_SIZE);
        int crc = u16LE(header, LOGO_CRC_OFFSET);
        if (crc != LOGO_CRC) {
            cart.close();
            throw new NotNDSRomException("Bad LOGO CRC");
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