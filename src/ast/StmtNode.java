package ast;

public abstract class StmtNode extends ASTNode implements BodyItem {
    protected StmtNode(int line, int col) {
        super(line, col);
    }
}