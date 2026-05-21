package visualizer.model;

import java.util.Objects;

public class RelationshipEdge {

    public ClassNode from, to;
    public String type;

    public RelationshipEdge(ClassNode f, ClassNode t, String ty) {
        from = f;
        to = t;
        type = ty;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        RelationshipEdge e = (RelationshipEdge) o;
        return from.name.equals(e.from.name) && to.name.equals(e.to.name) && type.equals(e.type);
    }

    @Override
    public int hashCode() {
        return Objects.hash(from.name, to.name, type);
    }
}
