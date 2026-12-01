package com.example.informationsystemslab1.exception.custom;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;

import java.util.Set;

public class InvalidImportDataException extends ConstraintViolationException {

    private final int recordNumber;

    public InvalidImportDataException(int recordNumber, Set<? extends ConstraintViolation<?>> violations) {
        super("Import file contains invalid lab work records", violations);
        this.recordNumber = recordNumber;
    }

    public int getRecordNumber() {
        return recordNumber;
    }
}
