package cis.strath.ThreadError;

import cis.strath.Interface.IWhiteboardState;
import java.awt.Color;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class SafeWhiteboardState implements IWhiteboardState {
    private static final int DEFAULT_WIDTH = 800;
    private static final int DEFAULT_HEIGHT = 600;
    private static final int GRID_SIZE = 10;

    private final int width;
    private final int height;
    private final Color[][] pixels;
    private final List<WhiteboardListener> listeners;
    private final ReadWriteLock stateLock;
    private final Lock[][] gridLocks;

    public SafeWhiteboardState(int width, int height) {
        this.width = width;
        this.height = height;
        this.pixels = new Color[width][height];
        this.listeners = new CopyOnWriteArrayList<>();
        this.stateLock = new ReentrantReadWriteLock();

        // Initialize grid locks
        this.gridLocks = new Lock[width / GRID_SIZE + 1][height / GRID_SIZE + 1];
        for (int i = 0; i < gridLocks.length; i++) {
            for (int j = 0; j < gridLocks[0].length; j++) {
                gridLocks[i][j] = new ReentrantLock();
            }
        }

        // Initialize with white background
        stateLock.writeLock().lock();
        try {
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    pixels[x][y] = Color.WHITE;
                }
            }
        } finally {
            stateLock.writeLock().unlock();
        }
    }

    public SafeWhiteboardState() {
        this(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    private int getGridX(int x) {
        return x / GRID_SIZE;
    }

    private int getGridY(int y) {
        return y / GRID_SIZE;
    }

    @Override
    public void drawPixel(int x, int y, Color color) {
        if (x < 0 || x >= width || y < 0 || y >= height)
            return;

        // Simulate some work to demonstrate thread safety
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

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

    // New method for atomic draw and verify
    public boolean drawAndVerifyPixel(int x, int y, Color color) {
        if (x < 0 || x >= width || y < 0 || y >= height)
            return false;

        int gridX = getGridX(x);
        int gridY = getGridY(y);

        gridLocks[gridX][gridY].lock();
        try {
            pixels[x][y] = color;
            notifyListeners(x, y, color);
            return color.equals(pixels[x][y]);
        } finally {
            gridLocks[gridX][gridY].unlock();
        }
    }

    @Override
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

    @Override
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

    @Override
    public void clear() {
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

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

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public int getHeight() {
        return height;
    }

    @Override
    public void addListener(WhiteboardListener listener) {
        listeners.add(listener);
    }

    @Override
    public void removeListener(WhiteboardListener listener) {
        listeners.remove(listener);
    }

    private void notifyListeners(int x, int y, Color color) {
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
