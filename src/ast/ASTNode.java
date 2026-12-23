package ast;

public abstract class ASTNode{
    private final int line;
    private final int col;

    protected ASTNode(int line, int col){
        this.line = line;
        this.col = col;
    }

    public int getLine(){
        return line;
    }

    public int getCol(){
        return col;
    }
}