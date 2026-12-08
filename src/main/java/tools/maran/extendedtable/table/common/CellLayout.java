package tools.maran.extendedtable.table.common;

import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.shape.Rectangle;

/// Clipping of the cells scrolled below the fixed cells, shared by the row skins of every table.
///
/// @author Marius Hanl
public final class CellLayout {

    private CellLayout() {
    }

    /// Clips the part of the given node left of the given x, which is overlapped by the fixed cells, so the fixed cells
    /// can stay transparent and show the row background of any theme. The previous clip of the node, e.g. the one of a
    /// cell skin, is restored when nothing is overlapped anymore.
    ///
    /// @param node
    ///         the node, e.g. a scrolled cell
    /// @param x
    ///         the x in the parent of the node, where the fixed cells end
    public static void clipLeftOf(Node node, double x) {
        Bounds bounds = node.getLayoutBounds();
        double overlap = node.parentToLocal(x, 0).getX() - bounds.getMinX();
        OverlapClip clip = node.getClip() instanceof OverlapClip overlapClip ? overlapClip : null;

        if (overlap <= 0) {
            resetClip(node, clip);
            return;
        }

        if (clip == null) {
            clip = createNewClip(node);
        }

        clip.setX(bounds.getMinX() + overlap);
        clip.setY(bounds.getMinY());
        clip.setWidth(Math.max(0, bounds.getWidth() - overlap));
        clip.setHeight(bounds.getHeight());
    }

    private static OverlapClip createNewClip(Node node) {
        OverlapClip clip = new OverlapClip(node.getClip());
        node.setClip(clip);
        return clip;
    }

    private static void resetClip(Node node, OverlapClip clip) {
        if (clip != null) {
            node.setClip(clip.previous);
        }
    }

    /// Clip set by [#clipLeftOf(Node, double)], which replaces the previous clip while overlapped.
    private static final class OverlapClip extends Rectangle {

        private final Node previous;

        private OverlapClip(Node previous) {
            this.previous = previous;
        }
    }
}
