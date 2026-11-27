package tools.maran.extendedtable.filter.popup;

import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import tools.maran.extendedtable.table.common.TableI18N;

/// Root container of the [FilterPopupControl], a `.context-menu` with the layout in its `.content`.
///
/// @param <T>
///         the list item type
/// @author Marius Hanl
class FilterPane<T> extends StackPane {

    private final CheckBox selectStateCbx;
    private final TextField filterTxt;
    private final ListView<T> itemListView;
    private final Label selectionIndicatorLbl;
    private final Button applyBtn;
    private final Button colResetBtn;
    private final Button resetBtn;

    FilterPane() {
        getStyleClass().addAll("context-menu", "filter-pane");

        selectStateCbx = new CheckBox();
        filterTxt = new TextField();
        HBox.setHgrow(filterTxt, Priority.ALWAYS);

        HBox header = new HBox(selectStateCbx, filterTxt);
        header.getStyleClass().add("header");

        itemListView = new ListView<>();
        selectionIndicatorLbl = new Label();

        applyBtn = new Button(TableI18N.message("apply"));
        applyBtn.setTooltip(new Tooltip(TableI18N.message("apply.desc")));
        applyBtn.setMaxWidth(Double.MAX_VALUE);
        // Only styled as default, as the popup consumes ENTER and applies with CTRL + ENTER.
        applyBtn.setDefaultButton(true);

        colResetBtn = new Button(TableI18N.message("reset.column"));
        colResetBtn.setTooltip(new Tooltip(TableI18N.message("reset.column.desc")));
        colResetBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(colResetBtn, Priority.ALWAYS);

        resetBtn = new Button(TableI18N.message("reset.column.all"));
        resetBtn.setTooltip(new Tooltip(TableI18N.message("reset.column.all.desc")));
        resetBtn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(resetBtn, Priority.ALWAYS);

        HBox resetButtons = new HBox(colResetBtn, resetBtn);
        resetButtons.getStyleClass().add("reset-buttons");

        VBox footer = new VBox(applyBtn, resetButtons);
        footer.getStyleClass().add("footer");

        VBox content = new VBox(header, itemListView, selectionIndicatorLbl, footer);
        content.getStyleClass().add("content");

        getChildren().add(content);
    }

    @Override
    public String getUserAgentStylesheet() {
        return FilterPane.class.getResource("filter-popup.css").toExternalForm();
    }

    Button getApplyButton() {
        return applyBtn;
    }

    TextField getFilterTextField() {
        return filterTxt;
    }

    ListView<T> getItemListView() {
        return itemListView;
    }

    Button getResetAllButton() {
        return resetBtn;
    }

    Button getResetColumnButton() {
        return colResetBtn;
    }

    CheckBox getSelectStateCheckBox() {
        return selectStateCbx;
    }

    Label getSelectionIndicatorLabel() {
        return selectionIndicatorLbl;
    }
}
