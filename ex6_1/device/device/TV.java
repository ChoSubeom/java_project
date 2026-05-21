package ex6_1.device.device;

public class TV extends Device {
    public TV(String name, int year) {
        super(name, year);
    }

    @Override
    public String getInfor() {
        return getname() + " " + getYear() + " $5000";
    }
}