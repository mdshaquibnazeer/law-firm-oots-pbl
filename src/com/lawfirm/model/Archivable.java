package com.lawfirm.model;

/** Records with legal history are archived rather than deleted. */
public interface Archivable {
    void archive();
    void restore();
    boolean isArchived();
}
