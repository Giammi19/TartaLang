package ast;

public class ColorNode extends StmtNode{
    private final String color;

    public ColorNode(String color, int line, int col){
        super(line, col);
        this.color = color;
    }

    public String getColor(){
        return color;
    }
}