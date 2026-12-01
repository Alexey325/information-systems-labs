package com.example.informationsystemslab1.exception.custom;

public class ImportRelationConflictException extends RuntimeException {

    private final int recordNumber;
    private final String field;

    public ImportRelationConflictException(int recordNumber, String field, String message) {
        super(message);
        this.recordNumber = recordNumber;
        this.field = field;
    }

    public int getRecordNumber() {
        return recordNumber;
    }

    public String getField() {
        return field;
    }
}
