package com.iskay.ops;

/** Thrown when the user cancels a running operation. Not an error. */
public class OperationCancelledException extends RuntimeException {

    public OperationCancelledException() {
        super("Operación cancelada");
    }
}
