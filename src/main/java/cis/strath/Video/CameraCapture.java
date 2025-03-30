package cis.strath.Video;

import org.bytedeco.javacpp.Loader;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.videoio.VideoCapture;

import java.util.function.Consumer;

public class CameraCapture implements Runnable {
    private final VideoCapture capture = new VideoCapture(0);
    private volatile boolean running = true;
    private Consumer<byte[]> onFrame;

    public void onFrameCaptured(Consumer<byte[]> callback) {
        this.onFrame = callback;
    }

    public void stop() {
        running = false;
    }

    @Override
    public void run() {
        if (!capture.isOpened()) {
            return;
        }

        Mat frame = new Mat();

        while (running) {
            if (capture.read(frame) && !frame.empty()) {
                MatOfByte buffer = new MatOfByte();
                Imgcodecs.imencode(".jpg", frame, buffer);
                byte[] data = buffer.toArray();

                if (onFrame != null) {
                    onFrame.accept(data);
                    System.out.println("RECEIVING WEBCAM DATA");
                }

                try {
                    Thread.sleep(100); // ~10fps
                } catch (InterruptedException ignored) {}
            }
        }

        capture.release();
    }
}
