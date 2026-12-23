package ast;

public abstract class ExprNode extends ASTNode{
    private Type type;

    protected ExprNode(int line, int col){
        super(line, col);
    }

    public Type getType(){
        return type;
    }

    public void setType(Type type){
        this.type = type;
    }
}