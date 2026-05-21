package ex6_1.device.device;

import ex6_1.device.usb.USBC;

public class S22 extends Device implements USBC {
    public S22(String name, int year) {
        super(name, year);
    }

    @Override
    public String getInfor() {
        return getname() + " " + getYear() + " $1400";
    }

    @Override
    public void readUSB() {
        System.out.println(getname() + ": USB read");
    }

    @Override
    public void writeUSB() {
        System.out.println(getname() + ": USB write");
    }

    @Override
    public void connectC() {
        System.out.println(getname() + ": USB-C connected");
    }
}