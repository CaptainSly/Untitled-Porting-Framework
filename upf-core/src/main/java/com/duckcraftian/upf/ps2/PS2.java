package com.duckcraftian.upf.ps2;

import com.duckcraftian.upf.ps2.gfx.GIF;
import com.duckcraftian.upf.ps2.gfx.GS;
import com.duckcraftian.upf.ps2.gfx.VIF;
import com.duckcraftian.upf.ps2.gfx.VU;

public class PS2 {

    public static final int ADDRESS_MASK = 0x1FFFFFF;
    public static final int MAX_TAGS = 100000;

    // VIF OpCodes
    public static final int OP_NOP = 0x00;
    public static final int OP_STCYCL = 0x01;
    public static final int OP_OFFSET = 0x02;
    public static final int OP_BASE = 0x03;
    public static final int OP_MSCAL = 0x14;
    public static final int OP_STMASK = 0x20;
    public static final int OP_STROW = 0x30;
    public static final int OP_MPG = 0x4A;
    public static final int OP_STCOL = 0x31;
    public static final int STCYCL_1_1 = 0x01000101;
    public static final int UNPACK_V4_32 = 0x6C000000;
    public static final int UNPACK_V2_16_AT_TOPS3 = 0x65008003;

    public static final int UPF_OP_UNPACK = 0xDEADBEEF;

    public static final int FORMAT_S32 = 0x0;
    public static final int FORMAT_V2_32 = 0x4;
    public static final int FORMAT_V2_16 = 0x5;
    public static final int FORMAT_V3_32 = 0x8;
    public static final int FORMAT_V4_32 = 0xC;

    // VU OpCodes
    public static final int VU_UPPER_NOP = 0x6F;
    public static final int VU_LOWER_NOP = 0x8000033C;
    public static final int OP_ILW = 0x04;
    public static final int OP_IADDIU = 0x08;
    public static final int OP_B = 0x20;
    public static final int OP_JR = 0x24;
    public static final int OP_SUB = 0x2c;
    public static final int OP_MADDz = 0x0A;
    public static final int OP_LQ = 0x00;
    public static final int OP_IBNE = 0x29;
    public static final int OP_IBLTZ = 0x2C;
    public static final int OP_LQI = 0xF4;
    public static final int OP_SQ = 0x01;
    public static final int OP_SQI = 0xF5;
    public static final int OP_IADD = 0xB0;
    public static final int OP_ISUB = 0xB1;
    public static final int OP_IADDI = 0xB2;
    public static final int OP_XTOP = 0x128;
    public static final int OP_XGKICK = 0x12C;
    public static final int OP_MULAx = 0x58;
    public static final int OP_MADDAy = 0x49;
    public static final int OP_MADDAz = 0x4A;
    public static final int OP_MADDw = 0x0B;
    public static final int OP_MAXx = 0x10;
    public static final int OP_MULq = 0x1C;
    public static final int OP_MINIi = 0x1F;
    public static final int OP_MADDq = 0x21;
    public static final int OP_MADD = 0x29;
    public static final int OP_MUL = 0x2A;
    public static final int OP_FTOI0 = 0x54;
    public static final int OP_FTOI4 = 0x55;
    public static final int OP_MULAz = 0x5A;
    public static final int OP_CLIP = 0x5F;
    public static final int OP_MULA = 0x6A;
    public static final int OP_ISW = 0x05;
    public static final int OP_DIV = 0xF8;
    public static final int OP_MFIR = 0xFD;

    // GS OpCodes
    public static final int GS_PRIM = 0x00;
    public static final int GS_RGBAQ = 0x01;
    public static final int GS_ST = 0x02;
    public static final int GS_UV = 0x03;
    public static final int GS_XYZF2 = 0x04;
    public static final int GS_XYZ2 = 0x05;
    public static final int GS_FOG = 0x0A;
    public static final int GS_XYZF3 = 0x0C;
    public static final int GS_XYZ3 = 0x0D;
    public static final int GS_HWREG = 0x54;

    public static final int GS_XYOFFSET_1 = 0x18;
    public static final int PRIM_TRIANGLE = 3;
    public static final int PRIM_STRIP = 4;
    public static final int PRIM_FAN = 5;

    // GIF OpCodes
    public static final int GIF_AD = 0x0E;
    public static final int GIF_NOP = 0x0F;

    // DMA Tags
    public static final int DMA_REFE = 0;
    public static final int DMA_CNT = 1;
    public static final int DMA_NEXT = 2;
    public static final int DMA_REF = 3;
    public static final int DMA_REFS = 4;
    public static final int DMA_CALL = 5;
    public static final int DMA_RET = 6;
    public static final int DMA_END = 7;

    // PS2 Hardware
    public static final byte[] RAM = new byte[32 * 1024 * 1024];
    public static final DMAChain DMA0 = new DMAChain();

    public static final GS GS0 = new GS();
    public static final GIF GIF0 = new GIF(GS0);

    public static final VU VU0 = new VU(VU.VUType.VU0);
    public static final VU VU1 = new VU(VU.VUType.VU1);

    public static final VIF VIF0 = new VIF(VU0);
    public static final VIF VIF1 = new VIF(VU1);


}