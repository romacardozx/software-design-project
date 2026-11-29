package ar.edu.unsam.ddso.tp.model.exceptions;

public class InactiveTagException extends DomainException {

    public InactiveTagException(String tagName) {
        super("Cannot assign inactive tag: " + tagName);
    }
}
