package ast;

public class ParamNode extends ASTNode{
    private final Type type;
    private final String name;

    public ParamNode(Type type, String name, int line, int col){
        super(line, col);
        this.type = type;
        this.name = name;
    }

    public Type getType(){
        return type;
    }

    public String getName(){
        return name;
    }
}