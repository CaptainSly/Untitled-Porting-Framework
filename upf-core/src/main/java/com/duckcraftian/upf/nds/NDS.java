package com.duckcraftian.upf.nds;

import com.duckcraftian.upf.nds.gfx.NDS2DEngine;

public class NDS {

    // File System
    public static final int HEADER_SIZE = 0x200;
    public static final int LOGO_CRC_OFFSET = 0x15C;
    public static final int LOGO_CRC = 0xCF56;
    public static final int FNT_OFFSET_FIELD = 0x40;
    public static final int FNT_SIZE_FIELD = 0x44;
    public static final int FAT_OFFSET_FIELD = 0x48;
    public static final int FAT_SIZE_FIELD = 0x4C;
    public static final int ROOT_DIR_ID = 0xF000;

    // NDS Hardware
    public static final NDS2DEngine ENGINE_A = new NDS2DEngine();
    public static final NDS2DEngine ENGINE_B = new NDS2DEngine();

}