uniform int bldcnt, bldalpha, bldy;

ivec3 alphaBlend(ivec3 top, ivec3 under, int line) {
    int bldalpha = reg(0x52, line);
    int eva = min(bldalpha & 31, 16);
    int evb = min((bldalpha >> 8) & 31, 16);
    return min((top * eva + under * evb) >> 4, ivec3(31));
}

ivec3 applyBlend(ivec3 top, ivec3 under, int topId, int underId, bool topSemi, int mask, int line) {
    int bldcnt = reg(0x50, line);
    bool secondOk = underId >= 0 && ((bldcnt >> (8 + underId)) & 1) != 0;
    if (topSemi && secondOk) return alphaBlend(top, under, line);

    if ((mask & 0x20) == 0 || ((bldcnt >> topId) & 1) == 0) return top;

    int mode = (bldcnt >> 6) & 3;
    int evy = min(reg(0x54, line) & 31, 16);

    if (mode == 1 && secondOk) return alphaBlend(top, under, line);
    if (mode == 2) return top + (((31 - top) * evy) >> 4);
    if (mode == 3) return top - ((top * evy) >> 4);
    return top;
}