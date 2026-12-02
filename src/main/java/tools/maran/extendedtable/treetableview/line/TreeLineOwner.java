package tools.maran.extendedtable.treetableview.line;

/// Interface for nodes which can show the tree lines of a [TreeLineDrawer] as their child, usually a cell.
///
/// @author Marius Hanl
public interface TreeLineOwner {

    /// Adds the given tree lines, when they are not added yet.
    ///
    /// @param treeLineDrawer
    ///         the tree lines
    void addTreeLines(TreeLineDrawer treeLineDrawer);

    /// Removes the given tree lines.
    ///
    /// @param treeLineDrawer
    ///         the tree lines
    void removeTreeLines(TreeLineDrawer treeLineDrawer);

}
