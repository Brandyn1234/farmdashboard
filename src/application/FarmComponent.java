package application;

import java.util.List;

/** Composite pattern: common interface for items (leaves) and item-containers (composites). */
public abstract class FarmComponent {
    protected String name;
    protected double price, x, y, length, width, height;
    protected FarmContainer parent;

    protected FarmComponent(String name, double price, double x, double y,
                            double length, double width, double height) {
        this.name = name;
        this.price = price;
        this.x = x;
        this.y = y;
        this.length = length;
        this.width = width;
        this.height = height;
    }

    public abstract boolean isContainer();

    public List<FarmComponent> getChildren() { return List.of(); }

    // ----- commands shared by items and item-containers -----
    public void delete() { if (parent != null) parent.remove(this); }
    public void setName(String name) { this.name = name; }
    public void setPrice(double price) { this.price = price; }
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setLength(double length) { this.length = length; }
    public void setWidth(double width) { this.width = width; }
    public void setHeight(double height) { this.height = height; }

    public String getName() { return name; }
    public double getPrice() { return price; }
    public double getX() { return x; }
    public double getY() { return y; }
    public double getLength() { return length; }
    public double getWidth() { return width; }
    public double getHeight() { return height; }
    public FarmContainer getParent() { return parent; }

    @Override
    public String toString() { return name; }
}
