# ExtendedTable project

`ExtendedTable` is a JavaFX library that extends the default `TableView` and `TreeTableView` with many new features like a very fast filter, validation, fixed column support, tree lines and more.

| Light                                                                                                 | Dark                                                                                                |
|-------------------------------------------------------------------------------------------------------|-----------------------------------------------------------------------------------------------------|
| ![Table light](https://github.com/Maran-Tools/extended-table/blob/demo/docs/table-light.webp)         | ![Table dark](https://github.com/Maran-Tools/extended-table/blob/demo/docs/table-dark.webp)         |
| ![TreeTable light](https://github.com/Maran-Tools/extended-table/blob/demo/docs/treetable-light.webp) | ![TreeTable dark](https://github.com/Maran-Tools/extended-table/blob/demo/docs/treetable-dark.webp) |

<details>
<summary>Filter, editable, fixed and invalid cells</summary>

| Light                                                                                               | Dark                                                                                              |
|-----------------------------------------------------------------------------------------------------|---------------------------------------------------------------------------------------------------|
| ![Filter light](https://github.com/Maran-Tools/extended-table/blob/demo/docs/filter-light.webp)     | ![Filter dark](https://github.com/Maran-Tools/extended-table/blob/demo/docs/filter-dark.webp)     |
| ![Showcase light](https://github.com/Maran-Tools/extended-table/blob/demo/docs/showcase-light.webp) | ![Showcase dark](https://github.com/Maran-Tools/extended-table/blob/demo/docs/showcase-dark.webp) |

</details>

## Table of Contents

- [Features](#features)
- [Installation](#installation)
    - [Requirements](#requirements)
    - [Maven](#maven)
    - [Gradle](#gradle)
- [Usage](#usage)
    - [ExtendedTableView](#extendedtableview)
    - [ExtendedTreeTableView](#extendedtreetableview)
    - [Filter](#filter)
    - [Styling](#styling)
- [Sampler](#sampler)
- [API and Motivation](#api-and-motivation)

---

## Features

- 📌 Fixed column support (also known as frozen columns)
- ✅ Validation Support
- 💬 Table Header
- 🔍 First class filter support
- 🌳 Tree line support to better see the indentation
- 🎨 Sane defaults for different kind of cells. Everything will just work and look good by default
- 📏 Optimized table columns
- ⚡ Built for large data sets
- 🌍 Localized texts (English and German out of the box)

## Installation

### Requirements

| Dependency | Version  |
|------------|----------|
| Java       | 25+      |
| JavaFX     | 25+      |

### Maven

```xml
<dependency>
    <groupId>tools.maran</groupId>
    <artifactId>extended-table</artifactId>
    <version>2.0.0</version>
</dependency>
```

### Gradle

```groovy
implementation 'tools.maran:extended-table:2.0.0'
```

## Usage

Both tables can replace their JavaFX counterpart, the main difference being the rows and columns. 
A read and a write function take the place of the cell value factory and commit, which is all that is needed for editing, validation and filtering.
The second difference is the data model: `setItems(...)` sets the *backing items*, while `getItems()` only returns the
rows currently visible. Items can be added to or removed from both, they are kept in sync. All filters are dropped with `restoreBackingItems()`.
Unlike in JavaFX, the extended columns are not sortable by default, which is enabled with `setSortable(true)`.

### ExtendedTableView

```java
ExtendedTableView<Person> tableView = new ExtendedTableView<>();
tableView.setEditable(true);
tableView.setValidationEnabled(true);
// Table Header API.
tableView.setHeaderText("Persons");
Button addButton = new Button("Add");
addButton.setOnAction(_ -> tableView.getBackingItems().add(new Person()));
tableView.getHeaderButtons().add(addButton);
// The first two columns stay in place while scrolling horizontally.
tableView.setFixedColumnCount(2);

StringTableColumn<Person> firstName = new StringTableColumn<>("First Name");
// How the value of this column is read from the item (row).
firstName.setReadFunction(Person::getFirstName);
// How the value is written back on commit. Setting it makes the column editable.
firstName.setWriteFunction(Person::setFirstName);
// Invalid cells get the :invalid pseudo-class, and the table itself becomes invalid.
firstName.setValidator(name -> name != null && !name.isBlank());

IntegerTableColumn<Person> age = new IntegerTableColumn<>("Age");
age.setReadFunction(Person::getAge);
age.setWriteFunction(Person::setAge);
age.setValidator(value -> value != null && value >= 0 && value <= 120);

tableView.getColumns().addAll(firstName, age);
tableView.setItems(FXCollections.observableArrayList(persons));
```

### ExtendedTreeTableView

The same table, but with `TreeItem`s and the `*TreeTableColumn` classes:

```java
ExtendedTreeTableView<Person> treeTableView = new ExtendedTreeTableView<>();
treeTableView.setEditable(true);
treeTableView.setValidationEnabled(true);
// Table Header API.
treeTableView.setHeaderText("Persons");
Button addButton = new Button("Add");
addButton.setOnAction(_ -> treeTableView.getBackingItems().add(new TreeItem<>(new Person())));
treeTableView.getHeaderButtons().add(addButton);
// The first two columns stay in place while scrolling horizontally.
treeTableView.setFixedColumnCount(2);
// Draws the lines which show what belongs to which parent.
treeTableView.setShowTreeLines(true);

StringTreeTableColumn<Person> firstName = new StringTreeTableColumn<>("First Name");
// How the value of this column is read from the item (row).
firstName.setReadFunction(Person::getFirstName);
// How the value is written back on commit. Setting it makes the column editable.
firstName.setWriteFunction(Person::setFirstName);
// Invalid cells get the :invalid pseudo-class, and the table itself becomes invalid.
firstName.setValidator(name -> name != null && !name.isBlank());

IntegerTreeTableColumn<Person> age = new IntegerTreeTableColumn<>("Age");
age.setReadFunction(Person::getAge);
age.setWriteFunction(Person::setAge);
age.setValidator(value -> value != null && value >= 0 && value <= 120);

treeTableView.getColumns().addAll(firstName, age);
// The items are the top level TreeItems. The root itself is created and hidden by the table.
treeTableView.setItems(FXCollections.observableArrayList(persons.stream().map(TreeItem::new).toList()));
```

### Filter

The filter popup opens with a right click on the column header.
The items in the filter popup will always match the underlying items of the table.
The popup is created by the filter popup factory of the column (`setFilterPopupFactory(..)`) when the filter is opened for the first time.
Developers can override it and set the `Comparator`, which sorts the items inside the filter, or the `FilterStrategy`, which decides when a text matches an item.
The column connects the popup to the table afterward.
With the default `FilterStrategy`, every whitespace separated word or double-quoted phrase must be contained in the item text, case-insensitive and in any order.

```java
firstName.setFilterPopupFactory(() -> {
    FilterPopupControl<Person> popupControl = new FilterPopupControl<>();
    popupControl.setComparator(Comparator.comparing(Person::getFirstName, String.CASE_INSENSITIVE_ORDER));
    popupControl.setFilterStrategy(filterText -> {
        String prefix = filterText.toLowerCase(Locale.ROOT);
        return itemText -> itemText.startsWith(prefix);
    });
    return popupControl;
});
```

### Styling

The cells set pseudo-classes. Only `:editing` has a default style, a ring like the focus, the others are up to the
application:

- `:invalid` on a cell whose value fails the validator of its column
- `:editable` on a cell that can be edited, i.e. its table, row, column and the cell itself are editable
- `:editing` on a cell that is edited

The cells of the editor columns have a style class for their type, shared by both tables: `text-input-cell` (with
`text-field-cell` or `text-area-cell`), `combo-box-cell` and `check-box-cell`. Like the cells of JavaFX, they also have
one per table, e.g. `text-field-table-cell` or `check-box-tree-table-cell`.

Cells of a fixed column have the `fixed-table-cell` or `fixed-tree-table-cell` style class. They are transparent, so
they show the row background of any theme.

```css
.table-cell:invalid,
.tree-table-cell:invalid {
    -fx-border-color: #FF3838;
    -fx-border-insets: 1;
}

.table-cell:editable,
.tree-table-cell:editable {
    -fx-font-weight: bold;
}

.table-cell:editing,
.tree-table-cell:editing {
    -fx-background-color: orange, -fx-control-inner-background;
    -fx-background-insets: 0, 2;
}

.fixed-table-cell,
.fixed-tree-table-cell {
    -fx-background-color: #8080801F;
    -fx-border-color: transparent -fx-text-box-border transparent transparent;
}
```

## Sampler

The sampler is in the tests and can be used to show examples and manually test the `ExtendedTableView` and the
`ExtendedTreeTableView`.

Launch the following class located in the tests:
```shell
tools.maran.extendedtable.manual.Sampler
```

## API and Motivation

### Motivation

The JavaFX `TableView` and `TreeTableView` are powerful, but everything beyond the basics may have to be built yourself (again): freezing columns, filtering, validating cells, editing without losing values and making a table with thousands of rows feel fast. 

`ExtendedTable` is the API contract for all new features, so a `TableView` can be swapped for an `ExtendedTableView` without rewriting much of the surrounding code.

The filter works in a different way than pretty much all other frameworks do. Instead of text based filter or a `FilteredList` that works with a `Predicate`, we are using the items directly from the table.
The filter basically just mirrors the table items and will set back the selected items directly on the table, no steps in between. So there is no need for e.g. live reload the table on every keystroke, or any other processing. 

During my testing back then, this was the fastest approach (by a lot) that works well with many items. 
Even over 100k items are no problem.
Also, the behavior is closer to spreadsheet tools like Excel, which might be more familiar to some users.

### API

Details about the API naming and changelog.

#### Naming

- Classes that replace a JavaFX counterpart use the `Extended` prefix: `ExtendedTableView`, `ExtendedTableRow`,
  `ExtendedTableCell`, ...
- Columns are named after the type they show: `StringTableColumn`, `IntegerTableColumn`, `LongTableColumn`,
  `DoubleTableColumn`, `CheckBoxTableColumn` and `GenericTableColumn` for everything else.
  The tree variants carry a `Tree` infix: `StringTreeTableColumn`, `GenericTreeTableColumn`, ...
- `readFunction` and `writeFunction` replace the cell value factory: *read* maps the item (row) to the value of the
  column, *write* is called on commit and makes the column editable. Text cells also need a `fromStringConverter`.
- `toStringConverter` and `fromStringConverter` define how a value is displayed and parsed back.
- *Items* are what the table currently shows, *backing items* are the full, unfiltered data model.

#### Changelog

##### Version 2.0.0

This release makes everything customizable with CSS, so custom themes work out of the box.

Breaking changes:

- Invalid cells have no built-in style anymore, style them with the `:invalid` pseudo-class
- The editors are plain controls styled by the theme, with additional style classes, see [Styling](#styling)
- Cells of fixed columns are transparent, the scrolled cells are clipped below them
- `TreeLineDrawer` is a `Path` added to a `TreeLineOwner`, use `-fx-stroke-width` instead of `-fx-size`
- `CheckBox` cells commit on action, so `fire()` commits but `setSelected()` does not, and a `null` value is editable
- Text cells without a `fromStringConverter` can not be edited, cells that can not be edited are validated as well
- The columns of an `ExtendedTableView` with bound items can not be filtered
- `ExtendedTable` has new methods for filtering and validation
- The `:show-header` pseudo-class is removed

Changes:

- `:editing` pseudo-class on the edited cell
- `ComboBox` cells are left aligned and show their text and the arrow of their `ComboBox`, which starts the edit
- `CheckBox` cells look like all other cells, show the text of `setReadFunction` and end the edit on focus loss
- The header `CheckBox` of a `CheckBoxTreeTableColumn` is disabled when the root is collapsed
- The filter icon uses `-fx-mark-color`
- The filter popup hides when the items change while it is shown, and filters again when its strategy changes
- Tree lines are sharp on every screen scale and follow their cell
- Improve the snapping of rows, fixed cells and scrolling
- Fix editing corner cases when rows are added or removed during the edit or by its commit, e.g. with `TAB`
- Fix the cell text being shown next to its editor, when the table is refreshed during the edit
- Fix `scrollIntoView` sometimes not scrolling, and the validation not following added or removed columns
- Fix the cells of an `ExtendedTreeTableView` not being centered vertically
- Fix the header of a replaced skin staying in the table, and `isShowHeader()` returning `false` by default
- Fix a right click on an item of the `FilterPopupControl` toggling it
- Various null pointer fixes and performance improvements

##### Version 1.1.0

This release contains minor breaking changes.

Breaking changes:

- `ExtendedTableView.setItems(list)` copies the list, so later changes to the list are no longer shown. In return,
  modifying the items while filtered no longer throws an exception. To keep the table in sync with the list, bind the
  backing items: `Bindings.bindContent(table.getBackingItems(), list)`
- The header label of the `ExtendedTableView` no longer uses `-fx-selection-bar-text` as text fill, like the
  `ExtendedTreeTableView`

Changes:

- Like spreadsheets, `SHORTCUT + C` copies the selected cells, `SHORTCUT + V` pastes into the focused cell
- Typing edits the focused text cell, `ENTER` starts the edit of any cell, `SPACE` toggles a `CheckBox` cell
- `TAB` / `SHIFT + TAB` while editing moves the edit to the next / previous editable cell, also with `CheckBox` and
  `ComboBox` cells
- The `ComboBox` popup opens when an edit starts
- Clicking the `CheckBox` or `ComboBox` of a cell selects the cell like a click elsewhere on it
- `effectivelyEditable` property on the cells, which is only `true` when the table, column, row and cell are editable
- Filter supports duplicate items and adding or removing items while filtered, the backing items stay sorted
- The `FilterPopupControl` uses the `context-menu` style and can be fully styled with custom CSS
- `ESC` in the list of the `FilterPopupControl` hides the popup
- Validation handles bound items, extractor updates, duplicates, hidden columns and replaced `TreeItem` values
- Tree lines, the disclosure node and the graphic follow the tree column, even when it is not the first or a fixed
  column
- Tree lines are redrawn when nested `TreeItem`s are added or removed
- More accurate horizontal scrolling with fixed columns
- Rows are snapped to whole pixels
- Cells, especially `CheckBox` cells, are styleable for `ExtendedTreeTableView` as well
- The header count has no leading space when no header text is set
- `setItems(getItems())` is a no-op
- Fix the select all `CheckBox` of the `FilterPopupControl` not selecting the matching items of a second search
- Fix a memory leak in rows
- Various performance improvements

##### Version 1.0.2

- Fix a rare issue where removing or adding nested `TreeItem`s did not retrigger the validation
- Optimize validation performance and memory usage
- Fix a bunch of potential NPEs, that usually only happen when overriding e.g. the Skin and changing the internal structure

##### Version 1.0.1

- Optimize `CheckBox` column state handling
- Improve `ExtendedTreeTableView` double click behavior
- Improve column autosizing
- Make it possible that the `FilterPopupControl` width/height can actually be set in code (Which apparently is normally ignored in JavaFX for popups) 
- Tooltips with a short description for all buttons in the `FilterPopupControl`

##### Version 1.0.0

- Initial release
