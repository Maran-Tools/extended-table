package tools.maran.extendedtable.table.common;

/// Cell which are interested in key events made by the user.
///
/// @author Marius Hanl
public interface KeyHandlingCell {

    /// Handles the key with the given text.
    ///
    /// @param text
    ///         the typed or pasted text, or null for SPACE
    /// @return true, when the key was handled and is consumed, false otherwise
    boolean handleKey(String text);
}
