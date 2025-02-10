package cis.strath;

public class Logger {
    public void info(String msg) {
        System.out.println(msg);
    }

    public void warn(String msg) {
        System.out.println(msg);
    }

    public void error(Exception msg) {
        System.out.println(msg.getMessage());
    }
}
