package ast;

public class TurnNode extends StmtNode{
    private final String direction;
    private final ExprNode angle;

    public TurnNode(String direction, ExprNode angle, int line, int col){
        super(line, col);
        this.direction = direction;
        this.angle = angle;
    }

    public String getDirection(){
        return direction;
    }

    public ExprNode getAngle(){
        return angle;
    }
}