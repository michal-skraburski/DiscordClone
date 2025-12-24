package cis.strath.Common;

import java.awt.*;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.ArrayList;
import java.util.List;

public class WhiteboardState {
    private static final int DEFAULT_WIDTH = 800;
    private static final int DEFAULT_HEIGHT = 600;
    private static final int GRID_SIZE = 10;

    private final int width;
    private final int height;
    private final Color[][] pixels;
    private final Lock[][] gridLocks;
    private final List<WhiteboardListener> listeners;

    public WhiteboardState(int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new Color[width][height];
        this.gridLocks = new Lock[width / GRID_SIZE + 1][height / GRID_SIZE + 1];
        this.listeners = new ArrayList<>();

        for (int i = 0; i < gridLocks.length; i++) {
            for (int j = 0; j < gridLocks[0].length; j++) {
                gridLocks[i][j] = new ReentrantLock();
            }
        }

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                pixels[x][y] = Color.WHITE;
            }
        }
    }

    public WhiteboardState() {
        this(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    private int getGridX(int x) {
        return x / GRID_SIZE;
    }

    private int getGridY(int y) {
        return y / GRID_SIZE;
    }

    public void drawPixel(int x, int y, Color color) {
        if (x < 0 || x >= width || y < 0 || y >= height)
            return;

        int gridX = getGridX(x);
        int gridY = getGridY(y);

        gridLocks[gridX][gridY].lock();
        try {
            pixels[x][y] = color;
            notifyListeners(x, y, color);
        } finally {
            gridLocks[gridX][gridY].unlock();
        }
    }

    public void drawLine(int x1, int y1, int x2, int y2, Color color) {
        int dx = Math.abs(x2 - x1);
        int dy = Math.abs(y2 - y1);
        int sx = x1 < x2 ? 1 : -1;
        int sy = y1 < y2 ? 1 : -1;
        int err = dx - dy;

        while (true) {
            drawPixel(x1, y1, color);

            if (x1 == x2 && y1 == y2)
                break;

            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                x1 += sx;
            }
            if (e2 < dx) {
                err += dx;
                y1 += sy;
            }
        }
    }

    public Color getPixel(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height)
            return null;

        int gridX = getGridX(x);
        int gridY = getGridY(y);

        gridLocks[gridX][gridY].lock();
        try {
            return pixels[x][y];
        } finally {
            gridLocks[gridX][gridY].unlock();
        }
    }

    public void clear() {
        for (int i = 0; i < gridLocks.length; i++) {
            for (int j = 0; j < gridLocks[0].length; j++) {
                gridLocks[i][j].lock();
            }
        }

        try {
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    pixels[x][y] = Color.WHITE;
                }
            }
            notifyListeners(-1, -1, null);
        } finally {
            for (int i = gridLocks.length - 1; i >= 0; i--) {
                for (int j = gridLocks[0].length - 1; j >= 0; j--) {
                    gridLocks[i][j].unlock();
                }
            }
        }
    }

    public interface WhiteboardListener {
        void onPixelChanged(int x, int y, Color color);

        void onCleared();
    }

    public void addListener(WhiteboardListener listener) {
        synchronized (listeners) {
            listeners.add(listener);
        }
    }

    public void removeListener(WhiteboardListener listener) {
        synchronized (listeners) {
            listeners.remove(listener);
        }
    }

    private void notifyListeners(int x, int y, Color color) {
        synchronized (listeners) {
            if (x == -1 && y == -1) {
                for (WhiteboardListener listener : listeners) {
                    listener.onCleared();
                }
            } else {
                for (WhiteboardListener listener : listeners) {
                    listener.onPixelChanged(x, y, color);
                }
            }
        }
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void handleWhiteboardMessage(WhiteboardMessage message) {
        switch (message.getType()) {
            case DRAW_PIXEL:
                drawPixel(message.getX1(), message.getY1(), message.getColor());
                break;
            case DRAW_LINE:
                drawLine(message.getX1(), message.getY1(), message.getX2(), message.getY2(), message.getColor());
                break;
            case CLEAR:
                clear();
                break;
            case REQUEST_STATE:
                if (message.getState() != null) {
                    for (int x = 0; x < width; x++) {
                        for (int y = 0; y < height; y++) {
                            drawPixel(x, y, message.getState()[x][y]);
                        }
                    }
                }
                break;
        }
    }
}
