uniform int win0h, win1h, win0v, win1v;
uniform int winin, winout;

bool insideWindow(int h, int v, ivec2 p) {
    int x1 = h >> 8;
    int x2 = h & 255;
    if (x2 > 240 || x1 > x2) x2 = 240;

    int y1 = v >> 8;
    int y2 = v & 255;
    if (y2 > 160 || y1 > y2) y2 = 160;

    return p.x >= x1 && p.x < x2 && p.y >= y1 && p.y < y2;
}

int windowMask(ivec2 p) {
    int dispcnt = reg(0x00, p.y);
    if ((dispcnt & 0xE000) == 0) return 0x3F;

    int winin = reg(0x48, p.y);
    if ((dispcnt & 0x2000) != 0 && insideWindow(reg(0x40, p.y), reg(0x44, p.y), p)) return winin & 0x3F;
    if ((dispcnt & 0x4000) != 0 && insideWindow(reg(0x42, p.y), reg(0x46, p.y), p)) return (winin >> 8) & 0x3F;
    return reg(0x4A, p.y) & 0x3F;
}