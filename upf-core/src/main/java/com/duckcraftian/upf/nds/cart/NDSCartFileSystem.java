package com.duckcraftian.upf.nds.cart;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.impl.IDisposable;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;

import static com.duckcraftian.upf.nds.NDS.*;
import static com.duckcraftian.upf.system.DataTypeHelper.*;
import static com.duckcraftian.upf.system.Utils.toHex;

public class NDSCartFileSystem implements IDisposable {

    private final NDSCartLoader cart;
    private final byte[] fnt, fat;

    public NDSCartFileSystem(Path path) throws IOException, URISyntaxException {
        cart = new NDSCartLoader(path);
        byte[] header = cart.read(0, HEADER_SIZE);
        long fntOffset = u32LE(header, FNT_OFFSET_FIELD);
        long fntSize = u32LE(header, FNT_SIZE_FIELD);
        long fatOffset = u32LE(header, FAT_OFFSET_FIELD);
        long fatSize = u32LE(header, FAT_SIZE_FIELD);
        fnt = cart.read(fntOffset, (int) fntSize);
        fat = cart.read(fatOffset, (int) fatSize);
    }

    public NDSCartFileSystem(String cartName) throws IOException, URISyntaxException {
        this(UPF.getEngineFolder("data").resolve(cartName));
    }

    public NDSCartEntry fileEntry(String name, int id) {
        long start = u32LE(fat, id * 8);
        long stop = u32LE(fat, id * 8 + 4);
        return new NDSCartEntry(name, id, start, stop - start, false);
    }

    public List<NDSCartEntry> listDir(int dirId) {
        int main = (dirId & 0x0FFF) * 8;
        int pos = (int) u32LE(fnt, main);
        int fileId = u16LE(fnt, main + 4);

        List<NDSCartEntry> entries = new ArrayList<>();
        while (true) {
            int lengthByte = u8(fnt, pos);
            if (lengthByte == 0) break;

            pos += 1;
            int nameLength = lengthByte & 0x7F;
            String name = ascii(fnt, pos, nameLength);
            pos += nameLength;

            if ((lengthByte & 0x80) != 0) {
                int childId = u16LE(fnt, pos);
                pos += 2;
                entries.add(new NDSCartEntry(name, childId, 0, 0, true));
            } else {
                entries.add(fileEntry(name, fileId));
                fileId += 1;
            }
        }

        return entries;
    }

    public List<NDSCartEntry> walk(int dirId, String prefix) {
        List<NDSCartEntry> result = new ArrayList<>();
        for (NDSCartEntry e : listDir(dirId)) {
            String path = prefix + e.name();
            if (e.isDir())
                result.addAll(walk(e.id(), path + "/"));
            else result.add(new NDSCartEntry(path, e.id(), e.offset(), e.size(), false));
        }

        return result;
    }

    public NDSCartEntry findFile(String path) {
        String[] parts = path.trim().split("/");
        if (parts.length == 0) return null;

        int dirID = ROOT_DIR_ID;
        for (int i = 0; i < parts.length; i++) {
            NDSCartEntry match = null;
            for (NDSCartEntry e : listDir(dirID)) {
                if (e.name().equalsIgnoreCase(parts[i])) {
                    match = e;
                    break;
                }
            }

            if (match == null) return null;
            if (i == parts.length - 1) return match;
            if (!match.isDir()) return null;
            dirID = match.id();
        }

        return null;
    }

    public byte[] readFile(NDSCartEntry entry) throws IOException {
        return cart.read(entry.offset(), (int) entry.size());
    }

    public byte[] readArm9() throws IOException {
        byte[] header = cart.read(0, HEADER_SIZE);
        int offset = (int) u32LE(header, 0x20);
        int size = (int) u32LE(header, 0x2C);
        return cart.read(offset, size);
    }

    public String hash(MessageDigest digest) throws IOException {
        byte[] all = cart.read(0, (int) cart.getTotalLength());
        digest.update(all);
        return toHex(digest.digest());
    }

    public byte[] getFnt() {
        return fnt;
    }

    public byte[] getFat() {
        return fat;
    }

    @Override
    public void onDispose() {
        cart.onDispose();
    }
}