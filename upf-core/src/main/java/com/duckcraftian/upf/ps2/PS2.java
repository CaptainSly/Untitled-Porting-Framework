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
    public static final int OP_STMOD = 0x05;
    public static final int OP_MSKPATH3 = 0x06;
    public static final int OP_MARK = 0x07;
    public static final int OP_FLUSHE = 0x10;
    public static final int OP_FLUSH = 0x11;
    public static final int OP_FLUSHA = 0x13;
    public static final int OP_MSCAL = 0x14;
    public static final int OP_MSCALF = 0x15;
    public static final int OP_MSCNT = 0x17;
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
    public static final int OP_MULq = 0x1C;
    public static final int OP_MINIi = 0x1F;
    public static final int OP_MADDq = 0x21;
    public static final int OP_MADD = 0x29;
    public static final int OP_MUL = 0x2A;
    public static final int OP_FTOI0 = 0x54;
    public static final int OP_FTOI4 = 0x55;
    public static final int OP_CLIP = 0x5F;
    public static final int OP_MULA = 0x6A;
    public static final int OP_ISW = 0x05;
    public static final int OP_DIV = 0xF8;
    public static final int OP_MFIR = 0xFD;
    public static final int OP_FCSET = 0x11;
    public static final int OP_FCAND = 0x12;
    public static final int OP_FMAND = 0x1A;
    public static final int OP_FCGET = 0x1C;
    public static final int OP_WAITQ = 0xFB;
    public static final int OP_MFP = 0x124;
    public static final int OP_ERSADD = 0x131;
    public static final int OP_ERCPR = 0x13A;
    public static final int OP_WAITP = 0x13B;
    public static final int OP_ISUBIU = 0x09;
    public static final int OP_BAL = 0x21;
    public static final int OP_JALR = 0x25;
    public static final int OP_IBEQ = 0x28;
    public static final int OP_IBGTZ = 0x2D;
    public static final int OP_IBLEZ = 0x2E;
    public static final int OP_IBGEZ = 0x2F;
    public static final int OP_IAND = 0xB4;
    public static final int OP_IOR = 0xB5;
    public static final int OP_MOVE = 0xF0;
    public static final int OP_MR32 = 0xF1;
    public static final int OP_MTIR = 0xFC;
    public static final int OP_ILWR = 0xFE;

    // Op Families
    public static final int OP_ADDbc = 0x00;
    public static final int OP_SUBbc = 0x04;
    public static final int OP_MADDbc = 0x08;
    public static final int OP_MSUBbc = 0x0C;
    public static final int OP_MAXbc = 0x10;
    public static final int OP_MINIbc = 0x14;
    public static final int OP_MULbc = 0x18;
    public static final int OP_ADDAbc = 0x40;
    public static final int OP_MADDAbc = 0x48;
    public static final int OP_MULAbc = 0x58;

    // Singles
    public static final int OP_ADDq = 0x20;
    public static final int OP_ADDi = 0x22;
    public static final int OP_ADD = 0x28;
    public static final int OP_MSUB = 0x2D;
    public static final int OP_OPMSUB = 0x2E;
    public static final int OP_ITOF0 = 0x50;
    public static final int OP_ABS = 0x5D;
    public static final int OP_ADDAi = 0x62;
    public static final int OP_MADDAi = 0x63;
    public static final int OP_MADDA = 0x69;
    public static final int OP_OPMULA = 0x6E;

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