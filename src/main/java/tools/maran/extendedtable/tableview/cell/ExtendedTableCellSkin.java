package tools.maran.extendedtable.tableview.cell;

import javafx.css.PseudoClass;
import javafx.scene.control.skin.TableCellSkin;

/// [TableCellSkin] for the [ExtendedTableCell].
///
/// @param <S>
///         the source type
/// @param <T>
///         the target type
public class ExtendedTableCellSkin<S, T> extends TableCellSkin<S, T> {

    private static final PseudoClass PSEUDO_CLASS_EDITABLE = PseudoClass.getPseudoClass("editable");
    private static final PseudoClass PSEUDO_CLASS_EDITING = PseudoClass.getPseudoClass("editing");

    private ExtendedTableCell<S, T> tableCell;

    /// Creates a new [ExtendedTableCellSkin] instance.
    ///
    /// @param tableCell
    ///         the [ExtendedTableCell] where this skin belongs to
    public ExtendedTableCellSkin(ExtendedTableCell<S, T> tableCell) {
        super(tableCell);
        this.tableCell = tableCell;

        registerInvalidationListener(tableCell.effectivelyEditableProperty(), _ -> updateEditablePseudoClass());
        registerInvalidationListener(tableCell.editingProperty(), _ -> updateEditingPseudoClass());

        updateEditablePseudoClass();
        updateEditingPseudoClass();
    }

    @Override
    public void dispose() {
        super.dispose();

        tableCell = null;
    }

    @Override
    protected void layoutChildren(double x, double y, double w, double h) {
        // Overwritten as JavaFX is calculating in some weird magic offset.
        layoutLabelInArea(x, y, w, h);
    }

    private void updateEditablePseudoClass() {
        tableCell.pseudoClassStateChanged(PSEUDO_CLASS_EDITABLE, tableCell.isEffectivelyEditable());
        tableCell.updateValidState();
    }

    private void updateEditingPseudoClass() {
        tableCell.pseudoClassStateChanged(PSEUDO_CLASS_EDITING, tableCell.isEditing());
    }
}
