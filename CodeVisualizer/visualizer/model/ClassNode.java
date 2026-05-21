package visualizer.model;

import java.awt.Point;
import java.io.File;

public class ClassNode {

    public String name;
    public int x, y;
    public File file;
    public int methodCount;

    public static final int BASE_RADIUS = 30;
    public static final int MIN_METHODS = 3;
    public static final int MAX_METHODS = 10;

    public ClassNode(String n, int x, int y, File f, int mc) {
        name = n;
        this.x = x;
        this.y = y;
        file = f;
        methodCount = mc;
    }

    public ClassNode copy() {
        return new ClassNode(name, x, y, file, methodCount);
    }

    public int getModelRadius() {
        if (methodCount <= MIN_METHODS)
            return BASE_RADIUS;
        if (methodCount >= MAX_METHODS)
            return BASE_RADIUS * 2;
        double ratio = (double) (methodCount - MIN_METHODS) / (MAX_METHODS - MIN_METHODS);
        return (int) (BASE_RADIUS + ratio * BASE_RADIUS);
    }

    public int getRadius(double scale) {
        return (int) (getModelRadius() * scale);
    }

    public boolean contains(Point p) {
        return p.distance(x, y) < getModelRadius();
    }
}
