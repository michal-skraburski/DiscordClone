package cis.strath.GUI;

import org.opencv.core.Core;

public class Main {
    public static void main(String[] args)
    {
        System.loadLibrary(Core.NATIVE_LIBRARY_NAME);

        ChatGUI.main(args);
    }
}
