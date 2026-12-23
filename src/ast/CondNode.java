package ast;

public abstract class CondNode extends ASTNode {
    private Type type;

    protected CondNode(int line, int col) {
        super(line, col);
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }
}