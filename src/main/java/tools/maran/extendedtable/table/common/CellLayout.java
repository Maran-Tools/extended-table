package tools.maran.extendedtable.table.common;

import javafx.beans.property.ObjectProperty;
import javafx.css.StyleOrigin;
import javafx.css.StyleableProperty;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.control.IndexedCell;
import javafx.scene.control.TextInputControl;
import javafx.scene.layout.Region;
import javafx.scene.shape.Rectangle;

/// Layout of the cells and their row content, shared by the row skins of every table.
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

    /// While editing, the editor fills the cell from the given x with the side insets of the cell as its padding, so its
    /// text stays in place, unless the application styles the padding. A [CellCheckBox] keeps its padding, as its box
    /// is centered. The editor draws the editing ring, as a theme may style the background of the cell, e.g. when
    /// selected.
    ///
    /// @param cell
    ///         the cell
    /// @param x
    ///         the x where the editor starts
    public static void layoutEditor(IndexedCell<?> cell, double x) {
        boolean isCheckBox = cell.getGraphic() instanceof CellCheckBox;
        if (!(isCheckBox || cell.getGraphic() instanceof TextInputControl
                || cell.getGraphic() instanceof CellComboBox<?>)) {
            return;
        }

        Region editor = (Region) cell.getGraphic();
        boolean isEditing = cell.isEditing();
        // Shifts the centered text like the one of the cell, without changing the height of the editor.
        double shift = cell.snapSpaceY((cell.snappedTopInset() - cell.snappedBottomInset()) / 2);
        Insets padding =
                isEditing ? new Insets(shift, cell.snappedRightInset(), -shift, cell.snappedLeftInset()) : Insets.EMPTY;
        if (!isCheckBox && !padding.equals(editor.getPadding()) && !isStyledByApplication(editor.paddingProperty())) {
            editor.setPadding(padding);
        }
        if (isEditing) {
            double editorX = cell.snapPositionX(x);
            editor.resizeRelocate(editorX, 0, cell.snapSpaceX(cell.getWidth() - editorX), cell.getHeight());
        }
    }

    private static OverlapClip createNewClip(Node node) {
        OverlapClip clip = new OverlapClip(node.getClip());
        node.setClip(clip);
        return clip;
    }

    private static boolean isStyledByApplication(ObjectProperty<?> property) {
        StyleOrigin origin = ((StyleableProperty<?>) property).getStyleOrigin();
        return origin == StyleOrigin.AUTHOR || origin == StyleOrigin.INLINE;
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
