package com.duckcraftian.upf.ps2.disc;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.console.disc.DiscEntry;
import com.duckcraftian.upf.impl.IDisposable;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

import static com.duckcraftian.upf.console.disc.DiscConstants.*;
import static com.duckcraftian.upf.system.DataTypeHelper.*;
import static com.duckcraftian.upf.system.Utils.toHex;

public class DiscFileSystem implements IDisposable {

    private IsoLoader disc;
    private long rootLba;
    private long rootLen;

    public DiscFileSystem(String discName) {
        this(UPF.getEngineFolder("data").resolve(discName));
    }

    public DiscFileSystem(Path discName) {
        try {
            disc = new IsoLoader(discName);
            readRootRecord();
        } catch (IOException | URISyntaxException e) {
            if (disc != null) disc.onDispose();
            throw new RuntimeException(e);
        }
    }

    private void readRootRecord() throws IOException {
        byte[] pvd = disc.readSector(PVD_SECTOR);

        rootLba = u32LE(pvd, ROOT_RECORD_OFFSET + REC_LBA_OFFSET);
        rootLen = u32LE(pvd, ROOT_RECORD_OFFSET + REC_SIZE_OFFSET);
    }

    public List<DiscEntry> listDir(long lba, long len) throws IOException {
        long sectors = (len + SECTOR_SIZE - 1) / SECTOR_SIZE;
        byte[] data = new byte[(int) (sectors * SECTOR_SIZE)];
        for (int i = 0; i < sectors; i++) {
            System.arraycopy(disc.readSector(lba + i), 0, data, i * SECTOR_SIZE, SECTOR_SIZE);
        }

        List<DiscEntry> entries = new ArrayList<>();
        int pos = 0;
        while (pos < len) {
            int recLen = u8(data, pos);
            if (recLen == 0) pos = (pos / SECTOR_SIZE + 1) * SECTOR_SIZE;
            else {
                long entryLba = u32LE(data, pos + REC_LBA_OFFSET);
                long entrySize = u32LE(data, pos + REC_SIZE_OFFSET);
                int flags = u8(data, pos + REC_FLAGS_OFFSET);
                int nameLen = u8(data, pos + REC_NAME_LEN_OFFSET);
                int first = u8(data, pos + REC_NAME_OFFSET);

                if (nameLen == 1 && (first == 0 || first == 1)) ;
                else {
                    String name = ascii(data, pos + REC_NAME_OFFSET, nameLen);
                    int semi = name.indexOf(";");
                    if (semi != -1) {
                        name = name.substring(0, semi);
                    }

                    boolean isDir = (flags & FLAG_DIRECTORY) != 0;
                    entries.add(new DiscEntry(name, entryLba, entrySize, isDir));
                }

                pos += recLen;
            }
        }

        return entries;
    }

    public List<DiscEntry> walk(long dirLba, long dirLen, String prefix) throws IOException {
        List<DiscEntry> result = new ArrayList<>();
        for (DiscEntry e : listDir(dirLba, dirLen)) {
            String path = prefix + e.name();
            if (e.isDir()) walk(e.lba(), e.size(), path + "/").forEach(result::add);
            else result.add(new DiscEntry(path, e.lba(), e.size(), false));
        }

        return result;
    }

    public byte[] readSectors(DiscEntry file, long firstSector, int count) throws IOException {
        int length = count * SECTOR_SIZE;
        byte[] out = new byte[length];
        for (int i = 0; i < count; i++) {
            byte[] sector = disc.readSector(file.lba() + firstSector + i);
            System.arraycopy(sector, 0, out, i * SECTOR_SIZE, SECTOR_SIZE);
        }

        return out;
    }

    public String hashFile(DiscEntry entry) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-1");
        long sectorCount = (entry.size() + SECTOR_SIZE - 1) / SECTOR_SIZE;
        long bytesLeft = entry.size();

        for (int i = 0; i < sectorCount; i++) {
            long discSector = entry.lba() + i;
            byte[] chunk = disc.readSector(discSector);

            long usable = Math.min(SECTOR_SIZE, bytesLeft);
            digest.update(chunk, 0, (int) usable);

            if (bytesLeft == 0)
                break;

            bytesLeft -= usable;
        }

        return toHex(digest.digest());
    }

    public byte[] readFile(DiscEntry entry) throws IOException {
        long sectors = (entry.size() + SECTOR_SIZE - 1) / SECTOR_SIZE;
        byte[] out = new byte[(int) entry.size()];

        for (int i = 0; i < sectors; i++) {
            int copied = i * SECTOR_SIZE;
            int remaining = (int) (entry.size() - copied);
            byte[] chunk = disc.readSector(entry.lba() + i);
            System.arraycopy(chunk, 0, out, i * SECTOR_SIZE, Math.min(SECTOR_SIZE, remaining));
        }

        return out;
    }

    public DiscEntry findFile(String path) throws IOException {
        List<String> parts = new ArrayList<>();
        for (String s : path.split("/"))
            if (!s.isEmpty())
                parts.add(s);

        if (parts.isEmpty())
            return null;

        long curLba = rootLba;
        long curLen = rootLen;

        for (int i = 0; i < parts.size(); i++) {
            String wanted = parts.get(i);
            boolean isLast = (i == parts.size() - 1);

            List<DiscEntry> entries = listDir(curLba, curLen);
            DiscEntry match = null;
            for (DiscEntry e : entries)
                if (e.name().equalsIgnoreCase(wanted)) {
                    match = e;
                    break;
                }

            if (match == null)
                return null;

            if (isLast)
                return match;

            if (!match.isDir())
                return null;

            curLba = match.lba();
            curLen = match.size();
        }

        return null;
    }

    public IsoLoader getDisc() {
        return disc;
    }

    public long getRootLen() {
        return rootLen;
    }

    public long getRootLba() {
        return rootLba;
    }

    @Override
    public void onDispose() {
        disc.onDispose();
    }
}