package ast;

public class MoveNode extends StmtNode{
    private final String direction;
    private final ExprNode distance;

    public MoveNode(String direction, ExprNode distance, int line, int col){
        super(line, col);
        this.direction = direction;
        this.distance = distance;
    }

    public String getDirection(){
        return direction;
    }

    public ExprNode getDistance(){
        return distance;
    }
}