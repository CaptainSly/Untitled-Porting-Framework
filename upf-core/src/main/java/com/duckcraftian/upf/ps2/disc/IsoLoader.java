package com.duckcraftian.upf.ps2.disc;

import com.duckcraftian.upf.UPF;
import com.duckcraftian.upf.console.RomLoader;
import com.duckcraftian.upf.ps2.disc.exceptions.NotIsoImageException;
import com.duckcraftian.upf.utils.FileUtils;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.net.URISyntaxException;
import java.nio.file.Path;

import static com.duckcraftian.upf.console.disc.DiscConstants.SECTOR_SIZE;

public class IsoLoader implements RomLoader {

    private final RandomAccessFile iso;
    private long size;
    private int totalSectors;

    public IsoLoader(String discName) throws IOException, URISyntaxException {
        this(UPF.getEngineFolder("data").resolve(discName));
    }

    public IsoLoader(Path discName) throws URISyntaxException, IOException {
        iso = new RandomAccessFile(FileUtils.resolveAssetFile(discName + ".iso"), "r");
        setup();
    }

    private void setup() throws IOException {
        size = iso.length();
        if ((size % SECTOR_SIZE) != 0) {
            iso.close();
            throw new NotIsoImageException("Not a plain 2048-byte ISO Image");
        }

        totalSectors = (int) (size / SECTOR_SIZE);
    }

    public byte[] readSector(long sector) throws IOException {
        if (sector < 0 || sector >= totalSectors) throw new IllegalArgumentException("Sector out of range");
        byte[] out = new byte[SECTOR_SIZE];
        iso.seek(sector * SECTOR_SIZE);
        iso.readFully(out);
        return out;
    }

    public int getTotalSectors() {
        return totalSectors;
    }

    public RandomAccessFile getIso() {
        return iso;
    }

    public long getSize() {
        return size;
    }

    @Override
    public void onDispose() {
        if (iso != null) {
            try {
                iso.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }
}