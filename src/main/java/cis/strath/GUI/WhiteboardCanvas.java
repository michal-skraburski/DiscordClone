package cis.strath.GUI;

import cis.strath.Common.WhiteboardMessage;
import cis.strath.Common.WhiteboardState;
import cis.strath.Interface.IClientConnection;
import cis.strath.Interface.IMessage;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.ToolBar;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import cis.strath.Common.Identity;

public class WhiteboardCanvas extends VBox implements WhiteboardState.WhiteboardListener {
    private final WhiteboardState whiteboard;
    private final IClientConnection clientConnection;
    private final Canvas canvas;
    private final GraphicsContext gc;
    private final Identity identity;
    private Color currentColor = Color.BLACK;
    private double lastX, lastY;
    private boolean isDrawing = false;

    public WhiteboardCanvas(WhiteboardState whiteboard, IClientConnection clientConnection, Identity identity) {
        this.whiteboard = whiteboard;
        this.clientConnection = clientConnection;
        this.identity = identity;
        
        ToolBar toolbar = new ToolBar();
        Color[] colors = {Color.BLACK, Color.RED, Color.GREEN, Color.BLUE, Color.YELLOW};
        for (Color color : colors) {
            Rectangle colorRect = new Rectangle(30, 30, color);
            colorRect.setStroke(Color.BLACK);
            colorRect.setStrokeWidth(1);
            Button colorButton = new Button();
            colorButton.setGraphic(colorRect);
            colorButton.setOnAction(e -> currentColor = color);
            toolbar.getItems().add(colorButton);
        }

        Button clearButton = new Button("Clear");
        clearButton.setOnAction(e -> clear());
        toolbar.getItems().add(clearButton);

        this.canvas = new Canvas(whiteboard.getWidth(), whiteboard.getHeight());
        this.gc = canvas.getGraphicsContext2D();
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());

        canvas.setOnMousePressed(e -> {
            isDrawing = true;
            lastX = e.getX();
            lastY = e.getY();
            drawPixel((int)lastX, (int)lastY);
        });

        canvas.setOnMouseReleased(e -> isDrawing = false);

        canvas.setOnMouseDragged(e -> {
            if (isDrawing) {
                drawLine((int)lastX, (int)lastY, (int)e.getX(), (int)e.getY());
                lastX = e.getX();
                lastY = e.getY();
            }
        });

        getChildren().addAll(toolbar, canvas);

        whiteboard.addListener(this);
    }

    private void drawPixel(int x, int y) {
        try {
            WhiteboardMessage message = new WhiteboardMessage(
                WhiteboardMessage.Type.DRAW_PIXEL, x, y, 0, 0, 
                new java.awt.Color((float)currentColor.getRed(), 
                                 (float)currentColor.getGreen(), 
                                 (float)currentColor.getBlue()),
                identity);
            clientConnection.sendMessage(message);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void drawLine(int x1, int y1, int x2, int y2) {
        try {
            WhiteboardMessage message = new WhiteboardMessage(
                WhiteboardMessage.Type.DRAW_LINE, x1, y1, x2, y2,
                new java.awt.Color((float)currentColor.getRed(), 
                                 (float)currentColor.getGreen(), 
                                 (float)currentColor.getBlue()),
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
    public void onPixelChanged(int x, int y, java.awt.Color color) {
        gc.setFill(Color.rgb(color.getRed(), color.getGreen(), color.getBlue()));
        gc.fillRect(x, y, 1, 1);
    }

    @Override
    public void onCleared() {
        gc.setFill(Color.WHITE);
        gc.fillRect(0, 0, canvas.getWidth(), canvas.getHeight());
    }
} 