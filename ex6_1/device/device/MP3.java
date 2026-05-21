package ex6_1.device.device;

import ex6_1.device.usb.USBA;

public class MP3 extends Device implements USBA {
    public MP3(String name, int year) {
        super(name, year);
    }

    @Override
    public String getInfor() {
        return getname() + " " + getYear() + " $120";
    }

    @Override
    public void readUSB() {
        System.out.println(getname() + ": USB read");
    }

    @Override
    public void connectA() {
        System.out.println(getname() + ": USB-A connected");
    }
}