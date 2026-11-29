package ar.edu.unsam.ddso.tp.model.exceptions;

public class DuplicateTagNameException extends ConflictDomainException {

    public DuplicateTagNameException(String name) {
        super("Tag already exists with name: " + name);
    }
}
