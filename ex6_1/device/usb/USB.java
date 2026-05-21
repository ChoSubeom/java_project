package ex6_1.device.usb;

public interface USB {
    void readUSB();
    default void writeUSB() {
        System.out.println("Can't write to USB");
    }
}