package com.nstut.openui.controls;

/** Integer columns keep the two strokes joined at every GUI scale. */
final class Checkmark {
    private Checkmark() {}

    interface Fill {
        void rect(int left, int top, int right, int bottom, int color);
    }

    static void draw(Fill fill, int x, int y, int size, int color) {
        int inset = Math.max(1, size / 6);
        int width = size - 2 * inset;
        if (width < 3) return;
        int stroke = Math.max(1, width / 4);
        int bend = width / 3;
        int bottom = y + (size + width - bend - 1 + stroke) / 2;
        for (int column = 0; column < width; column++) {
            int left = x + inset + column;
            int end = bottom - Math.abs(column - bend);
            fill.rect(left, end - stroke, left + 1, end, color);
        }
    }
}
