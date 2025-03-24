package cis.strath.GUI;

import cis.strath.Common.WhiteboardMessage;
import cis.strath.Common.WhiteboardState;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IMessage;
import cis.strath.Common.Identity;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;

public class WhiteboardPanel extends JPanel implements WhiteboardState.WhiteboardListener {
    private final WhiteboardState whiteboard;
    private final IClientConnection clientConnection;
    private final BufferedImage image;
    private final Graphics2D graphics;
    private final Identity identity;
    private Color currentColor = Color.BLACK;
    private Point lastPoint;
    private boolean isDrawing = false;

    public WhiteboardPanel(WhiteboardState whiteboard, IClientConnection clientConnection, Identity identity) {
        this.whiteboard = whiteboard;
        this.clientConnection = clientConnection;
        this.identity = identity;
        
        this.image = new BufferedImage(whiteboard.getWidth(), whiteboard.getHeight(), BufferedImage.TYPE_INT_RGB);
        this.graphics = image.createGraphics();
        this.graphics.setColor(Color.WHITE);
        this.graphics.fillRect(0, 0, whiteboard.getWidth(), whiteboard.getHeight());

        setPreferredSize(new Dimension(whiteboard.getWidth(), whiteboard.getHeight()));
        setBackground(Color.WHITE);

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                isDrawing = true;
                lastPoint = e.getPoint();
                drawPixel(e.getX(), e.getY());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                isDrawing = false;
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (isDrawing && lastPoint != null) {
                    drawLine(lastPoint.x, lastPoint.y, e.getX(), e.getY());
                    lastPoint = e.getPoint();
                }
            }
        });

        // Add color selection
        JPanel colorPanel = new JPanel();
        colorPanel.setLayout(new FlowLayout());
        
        Color[] colors = {Color.BLACK, Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW};
        for (Color color : colors) {
            JButton colorButton = new JButton();
            colorButton.setPreferredSize(new Dimension(30, 30));
            colorButton.setBackground(color);
            colorButton.setBorder(BorderFactory.createLineBorder(Color.BLACK));
            colorButton.addActionListener(e -> currentColor = color);
            colorPanel.add(colorButton);
        }

        // Add clear button
        JButton clearButton = new JButton("Clear");
        clearButton.addActionListener(e -> clear());
        colorPanel.add(clearButton);

        // Add color panel to the top
        setLayout(new BorderLayout());
        add(colorPanel, BorderLayout.NORTH);

        // Subscribe to whiteboard updates
        whiteboard.addListener(this);
    }

    private void drawPixel(int x, int y) {
        try {
            WhiteboardMessage message = new WhiteboardMessage(
                WhiteboardMessage.Type.DRAW_PIXEL, x, y, 0, 0, currentColor,
                identity);
            clientConnection.sendMessage(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void drawLine(int x1, int y1, int x2, int y2) {
        try {
            WhiteboardMessage message = new WhiteboardMessage(
                WhiteboardMessage.Type.DRAW_LINE, x1, y1, x2, y2, currentColor,
                identity);
            clientConnection.sendMessage(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void clear() {
        try {
            WhiteboardMessage message = new WhiteboardMessage(
                WhiteboardMessage.Type.CLEAR, 0, 0, 0, 0, null,
                identity);
            clientConnection.sendMessage(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        g.drawImage(image, 0, 0, null);
    }

    @Override
    public void onPixelChanged(int x, int y, Color color) {
        graphics.setColor(color);
        graphics.fillRect(x, y, 1, 1);
        repaint();
    }

    @Override
    public void onCleared() {
        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, whiteboard.getWidth(), whiteboard.getHeight());
        repaint();
    }
} 