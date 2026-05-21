package ex6_1.device.device;

public abstract class Device {
    private String name;
    private int year;

    Device(String name, int year) {
        this.name = name; this.year = year;
    }

    protected String getname() {
        return name;
    }

    protected int getYear() {
        return year;
    }

    public abstract String getInfor();
}