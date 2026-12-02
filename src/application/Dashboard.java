package application;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javafx.animation.Interpolator;
import javafx.animation.PathTransition;
import javafx.geometry.Insets;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Line;
import javafx.scene.shape.LineTo;
import javafx.scene.shape.MoveTo;
import javafx.scene.shape.Path;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Text;
import javafx.stage.Stage;
import javafx.util.Duration;

/** Singleton: only one dashboard can ever exist. */
public class Dashboard {

    private static Dashboard instance;

    public static Dashboard getInstance() {
        if (instance == null) instance = new Dashboard();
        return instance;
    }

    private static final double VIZ_W = 800, VIZ_H = 600, DRONE_SPEED = 250; // px per second

    private final FarmContainer root = new FarmContainer("Root", 0, 0, 0, VIZ_W, VIZ_H, 0);
    private final TreeView<FarmComponent> tree = new TreeView<>();
    private final Pane viz = new Pane();
    private final Group drone = buildDrone();
    private final BorderPane layout = new BorderPane();

    private final Button btnRename = new Button("Rename");
    private final Button btnLocation = new Button("Change Location");
    private final Button btnPrice = new Button("Change Price");
    private final Button btnDims = new Button("Change Dimensions");
    private final Button btnAddItem = new Button("Add Item");
    private final Button btnAddContainer = new Button("Add Item-Container");
    private final Button btnDelete = new Button("Delete");
    private final Button btnVisualize = new Button("Visualize");
    private final Button btnScenario = new Button("Load Test Scenario");
    private final Button btnGo = new Button("Go");
    private final RadioButton rbVisit = new RadioButton("Visit Item / Item Container");
    private final RadioButton rbScan = new RadioButton("Scan Farm");
    private final Label status = new Label("");

    private boolean flying = false;
    private boolean shown = false;

    private Dashboard() {
        // ---------- 1. Items / item containers ----------
        tree.setPrefSize(210, 330);
        tree.getSelectionModel().selectedItemProperty().addListener((o, a, b) -> {
            updateButtons();
            redraw();
        });

        Button[] cmdButtons = { btnRename, btnLocation, btnPrice, btnDims, btnAddItem, btnAddContainer, btnDelete };
        for (Button b : cmdButtons) b.setMaxWidth(Double.MAX_VALUE);
        VBox cmds = new VBox(6, title("Commands", 14), btnRename, btnLocation, btnPrice, btnDims,
                btnAddItem, btnAddContainer, btnDelete);
        cmds.setPrefWidth(180);

        btnRename.setOnAction(e -> rename());
        btnLocation.setOnAction(e -> changeLocation());
        btnPrice.setOnAction(e -> changePrice());
        btnDims.setOnAction(e -> changeDimensions());
        btnAddItem.setOnAction(e -> addComponent(false));
        btnAddContainer.setOnAction(e -> addComponent(true));
        btnDelete.setOnAction(e -> deleteSelected());
        btnVisualize.setOnAction(e -> redraw());
        btnScenario.setOnAction(e -> loadScenario());

        // ---------- 3. Drone actions ----------
        ToggleGroup tg = new ToggleGroup();
        rbVisit.setToggleGroup(tg);
        rbScan.setToggleGroup(tg);
        rbVisit.setSelected(true);
        btnGo.setOnAction(e -> go());

        VBox left = new VBox(12,
                title("1. Items / Item Containers", 16),
                new HBox(10, tree, cmds),
                new HBox(10, btnVisualize, btnScenario),
                new Separator(),
                title("3. Drone Actions", 16),
                rbVisit, rbScan, btnGo, status);
        left.setPrefWidth(430);
        left.setPadding(new Insets(0, 14, 0, 0));

        // ---------- 2. Visualization ----------
        viz.setMinSize(VIZ_W, VIZ_H);
        viz.setPrefSize(VIZ_W, VIZ_H);
        viz.setMaxSize(VIZ_W, VIZ_H);
        viz.setStyle("-fx-background-color: #f4f1e6; -fx-border-color: black;");
        viz.setClip(new Rectangle(VIZ_W, VIZ_H));
        VBox right = new VBox(8, title("2. Visualization (800, 600)", 16), viz);

        layout.setLeft(left);
        layout.setCenter(right);
        layout.setPadding(new Insets(12));

        refreshTree(root);
    }

    /** Shows the dashboard; a second call does nothing (single window). */
    public void show(Stage stage) {
        if (shown) return;
        shown = true;
        stage.setTitle("Farm Dashboard");
        stage.setScene(new Scene(layout, 1300, 700));
        stage.setResizable(false);
        stage.show();
    }

    // =====================================================================
    // Tree handling
    // =====================================================================
    private void refreshTree(FarmComponent select) {
        TreeItem<FarmComponent> top = build(root);
        tree.setRoot(top);
        TreeItem<FarmComponent> sel = find(top, select == null ? root : select);
        tree.getSelectionModel().select(sel == null ? top : sel);
        updateButtons();
        redraw();
    }

    private TreeItem<FarmComponent> build(FarmComponent c) {
        TreeItem<FarmComponent> t = new TreeItem<>(c);
        t.setExpanded(true);
        for (FarmComponent k : c.getChildren()) t.getChildren().add(build(k));
        return t;
    }

    private TreeItem<FarmComponent> find(TreeItem<FarmComponent> t, FarmComponent c) {
        if (t == null) return null;
        if (t.getValue() == c) return t;
        for (TreeItem<FarmComponent> k : t.getChildren()) {
            TreeItem<FarmComponent> r = find(k, c);
            if (r != null) return r;
        }
        return null;
    }

    private FarmComponent selected() {
        TreeItem<FarmComponent> t = tree.getSelectionModel().getSelectedItem();
        return t == null ? null : t.getValue();
    }

    private void updateButtons() {
        FarmComponent c = selected();
        boolean none = c == null;
        boolean editable = !none && c != root && !flying;
        btnRename.setDisable(!editable);
        btnLocation.setDisable(!editable);
        btnPrice.setDisable(!editable);
        btnDims.setDisable(!editable);
        btnDelete.setDisable(!editable);
        btnAddItem.setDisable(none || !c.isContainer() || flying);
        btnAddContainer.setDisable(none || !c.isContainer() || flying);
        btnGo.setDisable(flying);
    }

    // =====================================================================
    // Commands
    // =====================================================================
    private void rename() {
        FarmComponent c = selected();
        form("Rename", new String[] { "Name" }, new String[] { c.getName() }).ifPresent(v -> {
            c.setName(v[0]);
            refreshTree(c);
        });
    }

    private void changeLocation() {
        FarmComponent c = selected();
        form("Change Location", new String[] { "Location X", "Location Y" },
                new String[] { fmt(c.getX()), fmt(c.getY()) }).ifPresent(v -> safely(() -> {
                    double x = Double.parseDouble(v[0]), y = Double.parseDouble(v[1]);
                    c.setX(x);
                    c.setY(y);
                    refreshTree(c);
                }));
    }

    private void changePrice() {
        FarmComponent c = selected();
        form("Change Price", new String[] { "Price" }, new String[] { fmt(c.getPrice()) })
                .ifPresent(v -> safely(() -> {
                    c.setPrice(Double.parseDouble(v[0]));
                    refreshTree(c);
                }));
    }

    private void changeDimensions() {
        FarmComponent c = selected();
        form("Change Dimensions", new String[] { "Length", "Width", "Height" },
                new String[] { fmt(c.getLength()), fmt(c.getWidth()), fmt(c.getHeight()) })
                .ifPresent(v -> safely(() -> {
                    double l = Double.parseDouble(v[0]), w = Double.parseDouble(v[1]), h = Double.parseDouble(v[2]);
                    checkDims(l, w, h);
                    c.setLength(l);
                    c.setWidth(w);
                    c.setHeight(h);
                    refreshTree(c);
                }));
    }

    private void addComponent(boolean container) {
        FarmComponent sel = selected();
        if (!(sel instanceof FarmContainer parent)) return;
        String[] labels = { "Name", "Price", "Location X", "Location Y", "Length", "Width", "Height" };
        String[] defaults = { "", "0", fmt(parent.getX() + 10), fmt(parent.getY() + 10), "50", "50", "10" };
        form(container ? "Add Item-Container" : "Add Item", labels, defaults).ifPresent(v -> safely(() -> {
            String name = v[0].isEmpty() ? (container ? "New container" : "New item") : v[0];
            double price = Double.parseDouble(v[1]), x = Double.parseDouble(v[2]), y = Double.parseDouble(v[3]);
            double l = Double.parseDouble(v[4]), w = Double.parseDouble(v[5]), h = Double.parseDouble(v[6]);
            checkDims(l, w, h);
            FarmComponent created = container ? new FarmContainer(name, price, x, y, l, w, h)
                    : new FarmItem(name, price, x, y, l, w, h);
            parent.add(created);
            refreshTree(created);
        }));
    }

    private void deleteSelected() {
        FarmComponent c = selected();
        FarmContainer p = c.getParent();
        c.delete();
        refreshTree(p);
    }

    private void checkDims(double l, double w, double h) {
        if (l <= 0 || w <= 0 || h < 0) throw new IllegalArgumentException("bad dimensions");
    }

    private void safely(Runnable r) {
        try {
            r.run();
        } catch (IllegalArgumentException ex) {
            alert("Please enter valid numbers (length and width must be above 0).");
        }
    }

    // =====================================================================
    // Visualization
    // =====================================================================
    private void redraw() {
        viz.getChildren().clear();
        FarmComponent sel = selected();
        for (FarmComponent c : root.getChildren()) drawComponent(c, sel);
        viz.getChildren().add(drone);

        FarmItem d = findDrone(root);
        drone.setVisible(d != null);
        if (d != null && !flying) {
            drone.setTranslateX(cx(d));
            drone.setTranslateY(cy(d));
        }
    }

    private void drawComponent(FarmComponent c, FarmComponent sel) {
        // length = horizontal size (x direction), width = vertical size (y direction)
        Rectangle r = new Rectangle(c.getX(), c.getY(), c.getLength(), c.getWidth());
        r.setFill(c.isContainer() ? Color.web("#9ec5e8", 0.35) : Color.web("#f2c46d", 0.85));
        r.setStroke(c == sel ? Color.RED : Color.DARKSLATEGRAY);
        r.setStrokeWidth(c == sel ? 3 : 1.5);
        r.setOnMouseClicked(e -> {
            if (flying) return;
            TreeItem<FarmComponent> t = find(tree.getRoot(), c);
            if (t != null) tree.getSelectionModel().select(t);
        });

        Text label = new Text(c.getX() + 4, c.getY() + 14, c.getName());
        label.setMouseTransparent(true);
        viz.getChildren().addAll(r, label);

        for (FarmComponent k : c.getChildren()) drawComponent(k, sel);
    }

    private Group buildDrone() {
        Group g = new Group();
        for (int sx : new int[] { -1, 1 }) {
            for (int sy : new int[] { -1, 1 }) {
                Line arm = new Line(0, 0, sx * 11, sy * 11);
                arm.setStrokeWidth(2);
                g.getChildren().add(arm);
                g.getChildren().add(new Circle(sx * 11, sy * 11, 6, Color.rgb(70, 70, 70, 0.6)));
            }
        }
        g.getChildren().add(new Circle(0, 0, 5, Color.BLACK));
        g.setMouseTransparent(true);
        return g;
    }

    private FarmItem findDrone(FarmComponent c) {
        for (FarmComponent k : c.getChildren()) {
            if (k instanceof FarmItem && k.getName().equalsIgnoreCase("drone")) return (FarmItem) k;
            FarmItem r = findDrone(k);
            if (r != null) return r;
        }
        return null;
    }

    private double cx(FarmComponent c) { return c.getX() + c.getLength() / 2; }

    private double cy(FarmComponent c) { return c.getY() + c.getWidth() / 2; }

    // =====================================================================
    // Drone actions
    // =====================================================================
    private void go() {
        FarmItem d = findDrone(root);
        if (d == null) {
            alert("Add a command center with an item named \"Drone\" first.");
            return;
        }
        double homeX = cx(d), homeY = cy(d);
        List<double[]> pts = new ArrayList<>();

        if (rbScan.isSelected()) {
            boolean leftToRight = true;
            for (double y = 50; y < VIZ_H; y += 100) {
                pts.add(new double[] { leftToRight ? 40 : VIZ_W - 40, y });
                pts.add(new double[] { leftToRight ? VIZ_W - 40 : 40, y });
                leftToRight = !leftToRight;
            }
            status.setText("Scanning farm...");
        } else {
            FarmComponent target = selected();
            if (target == null || target == root) {
                alert("Select an item or item-container in the tree first.");
                return;
            }
            pts.add(new double[] { cx(target), cy(target) });
            status.setText("Flying to " + target.getName() + "...");
        }
        pts.add(new double[] { homeX, homeY }); // return to command center
        fly(pts);
    }

    private void fly(List<double[]> points) {
        double px = drone.getTranslateX(), py = drone.getTranslateY();
        Path path = new Path(new MoveTo(px, py));
        double len = 0;
        for (double[] p : points) {
            path.getElements().add(new LineTo(p[0], p[1]));
            len += Math.hypot(p[0] - px, p[1] - py);
            px = p[0];
            py = p[1];
        }
        if (len < 1) return;

        PathTransition pt = new PathTransition(Duration.seconds(len / DRONE_SPEED), path, drone);
        pt.setInterpolator(Interpolator.LINEAR);
        pt.setOnFinished(e -> {
            flying = false;
            status.setText("Drone is back at the command center.");
            updateButtons();
        });
        flying = true;
        updateButtons();
        pt.play();
    }

    // =====================================================================
    // Test scenario from the assignment
    // =====================================================================
    private void loadScenario() {
        if (flying) return;
        root.clear();

        FarmContainer barn = new FarmContainer("Barn", 50000, 50, 300, 300, 250, 20);
        FarmContainer livestock = new FarmContainer("Livestock-area", 8000, 70, 330, 160, 100, 10);
        livestock.add(new FarmItem("Cow", 1500, 90, 350, 50, 30, 5));
        barn.add(livestock);
        barn.add(new FarmItem("Milk-storage", 3000, 70, 450, 120, 80, 8));
        root.add(barn);

        FarmContainer storage = new FarmContainer("Storage-building", 20000, 400, 50, 220, 150, 15);
        storage.add(new FarmItem("Tractor", 40000, 420, 90, 80, 50, 6));
        storage.add(new FarmItem("Tiller", 5000, 520, 90, 80, 50, 4));
        root.add(storage);

        FarmContainer cc = new FarmContainer("Command-center", 10000, 20, 20, 200, 120, 10);
        cc.add(new FarmItem("Drone", 2500, 100, 50, 40, 40, 5));
        root.add(cc);

        root.add(new FarmItem("Soy-crop", 500, 450, 300, 300, 270, 0));

        status.setText("Test scenario loaded.");
        refreshTree(root);
    }

    // =====================================================================
    // Small UI helpers
    // =====================================================================
    private Label title(String text, int size) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: " + size + "; -fx-font-weight: bold;");
        return l;
    }

    private String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    private void alert(String msg) {
        new Alert(Alert.AlertType.WARNING, msg).showAndWait();
    }

    private Optional<String[]> form(String title, String[] labels, String[] defaults) {
        Dialog<String[]> dlg = new Dialog<>();
        dlg.setTitle(title);
        GridPane g = new GridPane();
        g.setHgap(8);
        g.setVgap(8);
        g.setPadding(new Insets(12));
        TextField[] f = new TextField[labels.length];
        for (int i = 0; i < labels.length; i++) {
            g.add(new Label(labels[i]), 0, i);
            f[i] = new TextField(defaults[i]);
            g.add(f[i], 1, i);
        }
        dlg.getDialogPane().setContent(g);
        dlg.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dlg.setResultConverter(bt -> {
            if (bt != ButtonType.OK) return null;
            String[] v = new String[f.length];
            for (int i = 0; i < f.length; i++) v[i] = f[i].getText().trim();
            return v;
        });
        return dlg.showAndWait();
    }
}
