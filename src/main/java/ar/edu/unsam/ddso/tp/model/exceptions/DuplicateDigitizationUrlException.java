package ar.edu.unsam.ddso.tp.model.exceptions;

public class DuplicateDigitizationUrlException extends ConflictDomainException {

    public DuplicateDigitizationUrlException(String url) {
        super("Piece already contains a digitization with URL: " + url);
    }
}
