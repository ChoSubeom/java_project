package ex6_1.device.hub;

import ex6_1.device.usb.*;

public class USBhub {
    private final USB[] usbs;
    private int idx;

    USBhub() {
        usbs = new USB[4];
        idx = 0;
    }

    public void addDevice(USB u) {
        if (u instanceof USBC)
            ((USBC) u).connectC();
        else if (u instanceof USBA)
            ((USBA) u).connectA();

        usbs[idx] = u;
        idx++;
    }

    public void readUSBs() {
        for (int i = 0; i < idx; i++)
            usbs[i].readUSB();
    }

    public void writeUSBs() {
        for (int i = 0; i < idx; i++)
            usbs[i].writeUSB();
    }
}