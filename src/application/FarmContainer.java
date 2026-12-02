package application;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Composite: an item-container (barn, room, command center...) holding items and other containers. */
public class FarmContainer extends FarmComponent {
    private final List<FarmComponent> children = new ArrayList<>();

    public FarmContainer(String name, double price, double x, double y,
                         double length, double width, double height) {
        super(name, price, x, y, length, width, height);
    }

    @Override
    public boolean isContainer() { return true; }

    @Override
    public List<FarmComponent> getChildren() { return Collections.unmodifiableList(children); }

    // ----- container commands -----
    public void add(FarmComponent c) {
        c.parent = this;
        children.add(c);
    }

    public void addItem(FarmItem item) { add(item); }

    public void addContainer(FarmContainer container) { add(container); }

    public void remove(FarmComponent c) {
        children.remove(c);
        c.parent = null;
    }

    public void clear() {
        for (FarmComponent c : children) c.parent = null;
        children.clear();
    }
}
