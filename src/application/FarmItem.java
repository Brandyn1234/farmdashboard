package application;

/** Leaf: a single item (cow, tractor, crop, drone...). */
public class FarmItem extends FarmComponent {

    public FarmItem(String name, double price, double x, double y,
                    double length, double width, double height) {
        super(name, price, x, y, length, width, height);
    }

    @Override
    public boolean isContainer() { return false; }
}
