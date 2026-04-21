package model;

public class Node {
    private final int id;
    private final double x;
    private final double y;
    private final NodeType type;

    public Node(int id, double x, double y, NodeType type) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.type = type;
    }

    public int getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public NodeType getType() {
        return type;
    }

    public double distanceTo(Node other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    @Override
    public String toString() {
        return "Node{id=" + id + ", x=" + x + ", y=" + y + ", type=" + type + "}";
    }
}