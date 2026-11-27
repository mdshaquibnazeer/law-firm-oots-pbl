package com.lawfirm.model;

/** Abstraction for anything that can be found with a free-text query. */
public interface Searchable {
    boolean matches(String query);

    /** Case-insensitive containment check shared by implementers. */
    static boolean contains(String text, String query) {
        return text != null && text.toLowerCase().contains(query.toLowerCase());
    }
}
