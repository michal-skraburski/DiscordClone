package cis.strath.Video;

import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import org.bytedeco.opencv.opencv_core.*;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;

import java.io.ByteArrayInputStream;

public class VideoSink {
    private final ImageView targetView;

    public VideoSink(ImageView view) {
        this.targetView = view;
    }

    public void showFrame(byte[] data) {
        Mat mat = Imgcodecs.imdecode(new MatOfByte(data), Imgcodecs.IMREAD_COLOR);
        if (!mat.empty()) {
            MatOfByte buf = new MatOfByte();
            Imgcodecs.imencode(".jpg", mat, buf);
            ByteArrayInputStream input = new ByteArrayInputStream(buf.toArray());
            Image fxImage = new Image(input);
            Platform.runLater(() -> targetView.setImage(fxImage));
        }
    }
}
