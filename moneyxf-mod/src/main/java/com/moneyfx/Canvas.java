package com.moneyfx;

public interface Canvas {
    int width();
    int height();
    void rect(int x1, int y1, int x2, int y2, int argb);
    /** The face from that player's skin. */
    void head(String name, int x, int y, int size);
    void text(String s, int centerX, int y, float scale, int argb);
}
