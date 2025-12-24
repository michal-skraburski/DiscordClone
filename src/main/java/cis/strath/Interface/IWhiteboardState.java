package cis.strath.Interface;

import java.awt.Color;

public interface IWhiteboardState {
    void drawPixel(int x, int y, Color color);
    void drawLine(int x1, int y1, int x2, int y2, Color color);
    void clear();
    Color getPixel(int x, int y);
    int getWidth();
    int getHeight();
    void addListener(WhiteboardListener listener);
    void removeListener(WhiteboardListener listener);

    interface WhiteboardListener {
        void onPixelChanged(int x, int y, Color color);
        void onCleared();
    }
} 